package com.campus.courseqa.document;

import com.campus.courseqa.common.exception.DocumentProcessingException;
import com.campus.courseqa.extraction.ChunkDraft;
import com.campus.courseqa.extraction.DocumentChunker;
import com.campus.courseqa.extraction.ExtractedBlock;
import com.campus.courseqa.extraction.ExtractionResult;
import com.campus.courseqa.extraction.ExtractorRegistry;
import com.campus.courseqa.extraction.TextNormalizer;
import com.campus.courseqa.knowledge.KnowledgeChunk;
import com.campus.courseqa.knowledge.KnowledgeChunkRepository;
import com.campus.courseqa.storage.DocumentStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Runs the document processing workflow for one document:
 *
 * <pre>
 *   UPLOADED --(tx 1: mark PROCESSING)--> extract text --> normalise --> chunk
 *        --> (tx 2: replace chunks, mark READY)             [success]
 *        --> (tx 3: mark FAILED + errorMessage)             [any failure]
 * </pre>
 *
 * TransactionTemplate is used instead of @Transactional so that the PROCESSING status is
 * committed immediately (the UI can show it) and so that one failed extraction never leaves
 * a half-written set of chunks in the database (transaction 2 is all-or-nothing).
 */
@Service
public class DocumentProcessingService {

    private static final Logger log = LoggerFactory.getLogger(DocumentProcessingService.class);

    private final CourseDocumentRepository documentRepository;
    private final KnowledgeChunkRepository chunkRepository;
    private final DocumentStorage storage;
    private final ExtractorRegistry extractorRegistry;
    private final DocumentChunker chunker;
    private final TransactionTemplate transactionTemplate;

    public DocumentProcessingService(CourseDocumentRepository documentRepository,
                                     KnowledgeChunkRepository chunkRepository,
                                     DocumentStorage storage,
                                     ExtractorRegistry extractorRegistry,
                                     DocumentChunker chunker,
                                     PlatformTransactionManager transactionManager) {
        this.documentRepository = documentRepository;
        this.chunkRepository = chunkRepository;
        this.storage = storage;
        this.extractorRegistry = extractorRegistry;
        this.chunker = chunker;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    /** Processes one document end-to-end. Never throws: all failures are stored in the FAILED state. */
    public void process(Long documentId) {
        ProcessingInput input;
        try {
            input = transactionTemplate.execute(status -> {
                CourseDocument document = documentRepository.findById(documentId).orElse(null);
                if (document == null) {
                    return null;
                }
                document.setStatus(DocumentStatus.PROCESSING);
                document.setErrorMessage(null);
                documentRepository.save(document);
                return new ProcessingInput(document.getStoredFilename(), document.getFileExtension());
            });
        } catch (Exception ex) {
            log.error("Could not mark document {} as PROCESSING", documentId, ex);
            return;
        }
        if (input == null) {
            log.info("Document {} was deleted before processing started; skipping", documentId);
            return;
        }

        try {
            Path path = storage.resolveSafely(input.storedFilename());
            if (!Files.isRegularFile(path)) {
                throw new DocumentProcessingException("The stored file is missing on disk and cannot be processed");
            }
            ExtractionResult extraction = extractorRegistry.forExtension(input.extension()).extract(path);

            List<ExtractedBlock> blocks = extraction.blocks().stream()
                    .map(block -> new ExtractedBlock(TextNormalizer.normalize(block.text()),
                            block.pageNumber(), block.sectionTitle()))
                    .filter(block -> !block.text().isEmpty())
                    .toList();
            if (blocks.isEmpty()) {
                throw new DocumentProcessingException(emptyTextMessage(input.extension()));
            }

            String fullText = blocks.stream().map(ExtractedBlock::text).collect(Collectors.joining("\n\n"));
            List<ChunkDraft> drafts = chunker.chunk(blocks);
            if (drafts.isEmpty()) {
                throw new DocumentProcessingException("No searchable text could be extracted from this document");
            }

            transactionTemplate.executeWithoutResult(status -> {
                // Delete previous chunks first (also clears the persistence context).
                chunkRepository.deleteByDocumentId(documentId);
                CourseDocument document = documentRepository.findById(documentId).orElse(null);
                if (document == null) {
                    return; // deleted while we were extracting
                }
                List<KnowledgeChunk> chunks = drafts.stream()
                        .map(d -> new KnowledgeChunk(document, d.chunkIndex(), d.sectionTitle(), d.pageStart(),
                                d.pageEnd(), d.charStart(), d.charEnd(), d.wordCount(), d.content()))
                        .toList();
                chunkRepository.saveAll(chunks);
                document.setStatus(DocumentStatus.READY);
                document.setChunkCount(chunks.size());
                document.setExtractedCharCount(fullText.length());
                document.setErrorMessage(null);
                document.setProcessedAt(Instant.now());
                documentRepository.save(document);
            });
            log.info("Document {} processed successfully: {} chunk(s), {} character(s)",
                    documentId, drafts.size(), fullText.length());
        } catch (DocumentProcessingException ex) {
            log.warn("Document {} processing failed: {}", documentId, ex.getMessage());
            markFailed(documentId, ex.getMessage());
        } catch (Exception ex) {
            log.error("Unexpected error while processing document {}", documentId, ex);
            markFailed(documentId, "Unexpected error while processing the document (" + ex.getClass().getSimpleName() + ")");
        }
    }

    /** Stores the FAILED state and removes any partially written chunks. */
    public void markFailed(Long documentId, String message) {
        String safeMessage = message == null || message.isBlank() ? "Document processing failed" : message;
        if (safeMessage.length() > 1000) {
            safeMessage = safeMessage.substring(0, 1000);
        }
        final String errorText = safeMessage;
        try {
            transactionTemplate.executeWithoutResult(status -> {
                chunkRepository.deleteByDocumentId(documentId);
                documentRepository.findById(documentId).ifPresent(document -> {
                    document.setStatus(DocumentStatus.FAILED);
                    document.setErrorMessage(errorText);
                    document.setChunkCount(0);
                    document.setExtractedCharCount(0);
                    document.setProcessedAt(Instant.now());
                    documentRepository.save(document);
                });
            });
        } catch (Exception ex) {
            log.error("Could not mark document {} as FAILED", documentId, ex);
        }
    }

    private static String emptyTextMessage(String extension) {
        return switch (extension) {
            case "pdf" -> "No extractable text was found. The PDF may be a scanned image; OCR is not supported";
            case "docx" -> "No extractable text was found in the Word document";
            default -> "The file contains no readable text";
        };
    }

    private record ProcessingInput(String storedFilename, String extension) {
    }
}
