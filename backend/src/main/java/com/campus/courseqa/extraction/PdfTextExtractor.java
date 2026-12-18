package com.campus.courseqa.extraction;

import com.campus.courseqa.common.exception.DocumentProcessingException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Extracts text from text-based PDF files with Apache PDFBox, page by page,
 * so every block keeps its real 1-based page number for citations.
 *
 * <p>Scanned (image-only) PDFs contain no text layer; OCR is out of scope, so such files
 * end in the FAILED state with a clear explanation.</p>
 */
@Component
public class PdfTextExtractor implements TextExtractor {

    private static final Pattern BLANK_LINE_SEPARATOR = Pattern.compile("\\R\\s*\\R+");

    @Override
    public String supportedExtension() {
        return "pdf";
    }

    @Override
    public ExtractionResult extract(Path file) {
        try (PDDocument document = Loader.loadPDF(file.toFile())) {
            int pageCount = document.getNumberOfPages();
            if (pageCount == 0) {
                throw new DocumentProcessingException("The PDF document has no pages");
            }
            PDFTextStripper stripper = new PDFTextStripper();
            List<ExtractedBlock> blocks = new ArrayList<>();
            for (int page = 1; page <= pageCount; page++) {
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                String pageText = stripper.getText(document);
                for (String paragraph : BLANK_LINE_SEPARATOR.split(pageText)) {
                    String cleaned = TextNormalizer.normalize(paragraph);
                    if (!cleaned.isEmpty()) {
                        // Page numbers are real positions reported by PDFBox; no section titles are guessed.
                        blocks.add(new ExtractedBlock(cleaned, page, null));
                    }
                }
            }
            return new ExtractionResult(blocks);
        } catch (InvalidPasswordException ex) {
            throw new DocumentProcessingException("The PDF is password-protected and cannot be processed");
        } catch (IOException ex) {
            throw new DocumentProcessingException("The PDF file appears to be corrupted or unreadable", ex);
        }
    }
}
