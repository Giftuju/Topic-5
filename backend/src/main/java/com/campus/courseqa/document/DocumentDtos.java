package com.campus.courseqa.document;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/** Request and response bodies for document management. */
public final class DocumentDtos {

    private DocumentDtos() {
    }

    public record DocumentResponse(
            Long id,
            Long courseId,
            String courseCode,
            String courseName,
            Long uploadedById,
            String uploadedByName,
            String title,
            String description,
            String originalFilename,
            String fileExtension,
            String contentType,
            long fileSize,
            DocumentStatus status,
            String errorMessage,
            int chunkCount,
            int extractedCharCount,
            Instant processedAt,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static DocumentResponse from(CourseDocument d) {
            return new DocumentResponse(
                    d.getId(),
                    d.getCourse().getId(), d.getCourse().getCode(), d.getCourse().getName(),
                    d.getUploadedBy().getId(), d.getUploadedBy().getFullName(),
                    d.getTitle(), d.getDescription(), d.getOriginalFilename(), d.getFileExtension(),
                    d.getContentType(), d.getFileSize(), d.getStatus(), d.getErrorMessage(),
                    d.getChunkCount(), d.getExtractedCharCount(), d.getProcessedAt(),
                    d.getCreatedAt(), d.getUpdatedAt());
        }
    }

    public record UpdateDocumentRequest(
            @NotBlank(message = "Title is required")
            @Size(max = 200, message = "Title must be at most 200 characters")
            String title,

            @Size(max = 1000, message = "Description must be at most 1000 characters")
            String description,

            @NotNull(message = "Course is required")
            Long courseId
    ) {
    }

    public record ChunkResponse(
            Long id,
            int chunkIndex,
            String sectionTitle,
            Integer pageStart,
            Integer pageEnd,
            int charStart,
            int charEnd,
            int wordCount,
            String content
    ) {
    }
}
