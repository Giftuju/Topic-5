package com.campus.courseqa.document;

import com.campus.courseqa.common.PageResponse;
import com.campus.courseqa.common.exception.BadRequestException;
import com.campus.courseqa.common.exception.ConflictException;
import com.campus.courseqa.common.exception.ForbiddenException;
import com.campus.courseqa.common.exception.NotFoundException;
import com.campus.courseqa.common.exception.UnauthorizedException;
import com.campus.courseqa.course.Course;
import com.campus.courseqa.course.CourseRepository;
import com.campus.courseqa.document.DocumentDtos.ChunkResponse;
import com.campus.courseqa.document.DocumentDtos.DocumentResponse;
import com.campus.courseqa.document.DocumentDtos.UpdateDocumentRequest;
import com.campus.courseqa.faq.FaqRepository;
import com.campus.courseqa.knowledge.KnowledgeChunk;
import com.campus.courseqa.knowledge.KnowledgeChunkRepository;
import com.campus.courseqa.security.CurrentUser;
import com.campus.courseqa.security.UserPrincipal;
import com.campus.courseqa.storage.DocumentStorage;
import com.campus.courseqa.storage.StorageException;
import com.campus.courseqa.user.Role;
import com.campus.courseqa.user.User;
import com.campus.courseqa.user.UserRepository;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Document management use cases. Every method enforces authorization on the server:
 * <ul>
 *   <li>Students can only see READY documents and download them;</li>
 *   <li>Instructors can upload to their own courses and manage only the documents they uploaded;</li>
 *   <li>Administrators can oversee and manage every document.</li>
 * </ul>
 */
@Service
public class DocumentService {

    private final CourseDocumentRepository documentRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final KnowledgeChunkRepository chunkRepository;
    private final FaqRepository faqRepository;
    private final FileValidator fileValidator;
    private final DocumentStorage storage;
    private final DocumentProcessingDispatcher processingDispatcher;
    private final CurrentUser currentUser;

    public DocumentService(CourseDocumentRepository documentRepository, CourseRepository courseRepository,
                           UserRepository userRepository, KnowledgeChunkRepository chunkRepository,
                           FaqRepository faqRepository, FileValidator fileValidator, DocumentStorage storage,
                           DocumentProcessingDispatcher processingDispatcher, CurrentUser currentUser) {
        this.documentRepository = documentRepository;
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
        this.chunkRepository = chunkRepository;
        this.faqRepository = faqRepository;
        this.fileValidator = fileValidator;
        this.storage = storage;
        this.processingDispatcher = processingDispatcher;
        this.currentUser = currentUser;
    }

    /** Validates, stores the file, inserts the metadata row (UPLOADED) and schedules processing. */
    @Transactional
    public DocumentResponse upload(Long courseId, String title, String description, MultipartFile file) {
        UserPrincipal principal = currentUser.require();
        requireUploadRole(principal);

        Course course = courseRepository.findWithDetailsById(courseId)
                .orElseThrow(() -> new NotFoundException("Course not found"));
        if (principal.getRole() == Role.INSTRUCTOR && !course.getInstructor().getId().equals(principal.getId())) {
            throw new ForbiddenException("You can only upload documents to courses assigned to you");
        }

        String extension = fileValidator.validate(file);
        String storedFilename;
        try {
            storedFilename = storage.store(file.getInputStream(), extension);
        } catch (IOException ex) {
            throw new StorageException("Failed to read the uploaded file", ex);
        }

        try {
            String originalFilename = sanitizeOriginalFilename(file.getOriginalFilename(), extension);
            String docTitle = (title == null || title.isBlank()) ? titleFromFilename(originalFilename) : title.trim();
            if (docTitle.length() > 200) {
                throw new BadRequestException("Title must be at most 200 characters");
            }
            String cleanDescription = trimToNull(description);
            if (cleanDescription != null && cleanDescription.length() > 1000) {
                throw new BadRequestException("Description must be at most 1000 characters");
            }
            String contentType = trimToNull(file.getContentType());
            if (contentType != null && contentType.length() > 100) {
                contentType = contentType.substring(0, 100);
            }
            User uploader = userRepository.findById(principal.getId())
                    .orElseThrow(() -> new UnauthorizedException("User account no longer exists"));

            CourseDocument document = new CourseDocument(course, uploader, docTitle, cleanDescription,
                    originalFilename, storedFilename, extension, contentType, file.getSize());
            document = documentRepository.save(document);

            processingDispatcher.dispatchAfterCommit(document.getId());

            CourseDocument refreshed = documentRepository.findWithDetailsById(document.getId()).orElse(document);
            return DocumentResponse.from(refreshed);
        } catch (RuntimeException ex) {
            // Database insert failed after the file was written: do not leave an orphan file behind.
            storage.deleteQuietly(storedFilename);
            throw ex;
        }
    }

    /** Management list: all documents for ADMIN, only their own uploads for INSTRUCTOR. */
    @Transactional(readOnly = true)
    public List<DocumentResponse> listManaged(Long courseId, DocumentStatus status, String query) {
        UserPrincipal principal = currentUser.require();
        if (principal.getRole() == Role.STUDENT) {
            throw new ForbiddenException("Students cannot access the document management list");
        }
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return documentRepository.findAllWithDetails().stream()
                .filter(d -> principal.getRole() == Role.ADMIN || d.getUploadedBy().getId().equals(principal.getId()))
                .filter(d -> courseId == null || d.getCourse().getId().equals(courseId))
                .filter(d -> status == null || d.getStatus() == status)
                .filter(d -> needle.isEmpty()
                        || d.getTitle().toLowerCase(Locale.ROOT).contains(needle)
                        || d.getOriginalFilename().toLowerCase(Locale.ROOT).contains(needle))
                .map(DocumentResponse::from)
                .toList();
    }

    /** Students only see READY documents; owners and admins see every state. */
    @Transactional(readOnly = true)
    public DocumentResponse get(Long id) {
        UserPrincipal principal = currentUser.require();
        CourseDocument document = findWithDetails(id);
        if (principal.getRole() == Role.STUDENT && document.getStatus() != DocumentStatus.READY) {
            throw new NotFoundException("Document not found");
        }
        return DocumentResponse.from(document);
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> listReadyByCourse(Long courseId) {
        currentUser.require();
        if (!courseRepository.existsById(courseId)) {
            throw new NotFoundException("Course not found");
        }
        return documentRepository.findByCourseIdAndStatusWithDetails(courseId, DocumentStatus.READY).stream()
                .map(DocumentResponse::from)
                .toList();
    }

    @Transactional
    public DocumentResponse update(Long id, UpdateDocumentRequest request) {
        UserPrincipal principal = currentUser.require();
        CourseDocument document = findWithDetails(id);
        requireManageAccess(document, principal);

        if (!document.getCourse().getId().equals(request.courseId())) {
            Course target = courseRepository.findWithDetailsById(request.courseId())
                    .orElseThrow(() -> new NotFoundException("Target course not found"));
            if (principal.getRole() == Role.INSTRUCTOR
                    && !target.getInstructor().getId().equals(principal.getId())) {
                throw new ForbiddenException("You can only move documents to a course assigned to you");
            }
            long linkedFaqs = faqRepository.countByDocumentId(id);
            if (linkedFaqs > 0) {
                throw new ConflictException("This document is linked to " + linkedFaqs
                        + " FAQ(s). Remove the FAQ link(s) before moving it to another course");
            }
            document.setCourse(target);
        }
        document.setTitle(request.title().trim());
        document.setDescription(trimToNull(request.description()));
        // saveAndFlush runs the @PreUpdate callback now, so the response carries the new updatedAt.
        return DocumentResponse.from(documentRepository.saveAndFlush(document));
    }

    /** Deletes chunks and metadata in one transaction; the file on disk is removed after commit. */
    @Transactional
    public void delete(Long id) {
        UserPrincipal principal = currentUser.require();
        CourseDocument document = findWithDetails(id);
        requireManageAccess(document, principal);

        String storedFilename = document.getStoredFilename();
        // Chunks first (the bulk delete also clears the persistence context), then the document row.
        // The database cascades/sets NULL on dependent rows (passages keep their text snapshot).
        chunkRepository.deleteByDocumentId(id);
        documentRepository.deleteById(id);
        runAfterCommit(() -> storage.deleteQuietly(storedFilename));
    }

    @Transactional
    public DocumentResponse reprocess(Long id) {
        UserPrincipal principal = currentUser.require();
        CourseDocument document = findWithDetails(id);
        requireManageAccess(document, principal);
        if (document.getStatus() == DocumentStatus.PROCESSING) {
            throw new ConflictException("This document is already being processed");
        }
        document.setStatus(DocumentStatus.UPLOADED);
        document.setErrorMessage(null);
        document.setProcessedAt(null);
        documentRepository.save(document);
        processingDispatcher.dispatchAfterCommit(id);
        CourseDocument refreshed = documentRepository.findWithDetailsById(id).orElse(document);
        return DocumentResponse.from(refreshed);
    }

    /** Metadata of the stored file plus a safe download filename and content type. */
    @Transactional(readOnly = true)
    public DownloadFile download(Long id) {
        UserPrincipal principal = currentUser.require();
        CourseDocument document = findWithDetails(id);
        boolean ownerOrAdmin = principal.getRole() == Role.ADMIN
                || document.getUploadedBy().getId().equals(principal.getId());
        if (!ownerOrAdmin && document.getStatus() != DocumentStatus.READY) {
            throw new NotFoundException("Document not found");
        }
        Resource resource = storage.loadAsResource(document.getStoredFilename());
        String contentType = switch (document.getFileExtension()) {
            case "pdf" -> "application/pdf";
            case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "md" -> "text/markdown; charset=UTF-8";
            default -> "text/plain; charset=UTF-8";
        };
        return new DownloadFile(resource, document.getOriginalFilename(), contentType);
    }

    /** Paginated chunk preview for the document owner / administrator. */
    @Transactional(readOnly = true)
    public PageResponse<ChunkResponse> chunks(Long id, int page, int size) {
        UserPrincipal principal = currentUser.require();
        CourseDocument document = findWithDetails(id);
        requireManageAccess(document, principal);
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        Page<KnowledgeChunk> result = chunkRepository.findByDocumentIdOrderByChunkIndexAsc(
                id, PageRequest.of(safePage, safeSize));
        return PageResponse.from(result, chunk -> new ChunkResponse(
                chunk.getId(), chunk.getChunkIndex(), chunk.getSectionTitle(), chunk.getPageStart(),
                chunk.getPageEnd(), chunk.getCharStart(), chunk.getCharEnd(), chunk.getWordCount(),
                chunk.getContent()));
    }

    private CourseDocument findWithDetails(Long id) {
        return documentRepository.findWithDetailsById(id)
                .orElseThrow(() -> new NotFoundException("Document not found"));
    }

    private static void requireUploadRole(UserPrincipal principal) {
        if (principal.getRole() != Role.INSTRUCTOR && principal.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Only instructors and administrators can upload documents");
        }
    }

    private static void requireManageAccess(CourseDocument document, UserPrincipal principal) {
        if (principal.getRole() == Role.ADMIN) {
            return;
        }
        if (principal.getRole() == Role.INSTRUCTOR
                && Objects.equals(document.getUploadedBy().getId(), principal.getId())) {
            return;
        }
        throw new ForbiddenException("You can only manage documents that you uploaded");
    }

    private static String sanitizeOriginalFilename(String originalFilename, String extension) {
        String name = originalFilename == null ? "" : originalFilename.trim();
        int lastSlash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (lastSlash >= 0) {
            name = name.substring(lastSlash + 1);
        }
        name = name.replaceAll("[\\p{Cntrl}]", "").trim();
        if (name.isEmpty()) {
            name = "document." + extension;
        }
        return name.length() <= 255 ? name : name.substring(0, 255);
    }

    private static String titleFromFilename(String filename) {
        int dot = filename.lastIndexOf('.');
        String base = dot > 0 ? filename.substring(0, dot) : filename;
        base = base.trim();
        if (base.isEmpty()) {
            return "Untitled document";
        }
        return base.length() <= 200 ? base : base.substring(0, 200).trim();
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static void runAfterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }

    /** Internal carrier for a document download (not serialised as JSON). */
    public record DownloadFile(Resource resource, String filename, String contentType) {
    }
}
