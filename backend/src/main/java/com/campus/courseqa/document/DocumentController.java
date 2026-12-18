package com.campus.courseqa.document;

import com.campus.courseqa.common.PageResponse;
import com.campus.courseqa.document.DocumentDtos.ChunkResponse;
import com.campus.courseqa.document.DocumentDtos.DocumentResponse;
import com.campus.courseqa.document.DocumentDtos.UpdateDocumentRequest;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * /api/documents — upload and management of course materials.
 * Role checks are done twice on purpose: @PreAuthorize blocks the wrong role at the door,
 * and DocumentService re-checks ownership (which user uploaded which document).
 */
@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponse upload(@RequestParam("file") MultipartFile file,
                                   @RequestParam("courseId") Long courseId,
                                   @RequestParam(required = false) String title,
                                   @RequestParam(required = false) String description) {
        return documentService.upload(courseId, title, description, file);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public List<DocumentResponse> list(@RequestParam(required = false) Long courseId,
                                       @RequestParam(required = false) DocumentStatus status,
                                       @RequestParam(required = false) String q) {
        return documentService.listManaged(courseId, status, q);
    }

    /** READY documents of one course — visible to every signed-in user (students browse materials). */
    @GetMapping("/course/{courseId}")
    public List<DocumentResponse> readyByCourse(@PathVariable Long courseId) {
        return documentService.listReadyByCourse(courseId);
    }

    @GetMapping("/{id}")
    public DocumentResponse get(@PathVariable Long id) {
        return documentService.get(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public DocumentResponse update(@PathVariable Long id, @Valid @RequestBody UpdateDocumentRequest request) {
        return documentService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        documentService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/reprocess")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public DocumentResponse reprocess(@PathVariable Long id) {
        return documentService.reprocess(id);
    }

    @GetMapping("/{id}/chunks")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public PageResponse<ChunkResponse> chunks(@PathVariable Long id,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "20") int size) {
        return documentService.chunks(id, page, size);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable Long id) {
        DocumentService.DownloadFile file = documentService.download(id);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(file.filename(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(file.resource());
    }
}
