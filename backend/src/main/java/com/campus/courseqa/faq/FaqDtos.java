package com.campus.courseqa.faq;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/** Request and response bodies for FAQ management. */
public final class FaqDtos {

    private FaqDtos() {
    }

    public record FaqRequest(
            @NotBlank(message = "Question is required")
            @Size(max = 500, message = "Question must be at most 500 characters")
            @Pattern(regexp = "(?s).*[\\p{L}\\p{N}].*", message = "Question must contain at least one letter or digit")
            String question,

            @NotBlank(message = "Answer is required")
            @Size(max = 20000, message = "Answer must be at most 20000 characters")
            String answer,

            @Size(max = 500, message = "Keywords must be at most 500 characters")
            String keywords,

            @Min(value = 0, message = "Priority must be between 0 and 1000")
            @Max(value = 1000, message = "Priority must be between 0 and 1000")
            Integer priority,

            Boolean active,

            Long courseId,

            Long documentId
    ) {
    }

    public record FaqResponse(
            Long id,
            Long courseId,
            String courseName,
            Long documentId,
            String documentTitle,
            String question,
            String answer,
            String keywords,
            int priority,
            boolean active,
            Long createdById,
            String createdByName,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static FaqResponse from(Faq faq) {
            return new FaqResponse(
                    faq.getId(),
                    faq.getCourse() == null ? null : faq.getCourse().getId(),
                    faq.getCourse() == null ? null : faq.getCourse().getName(),
                    faq.getDocument() == null ? null : faq.getDocument().getId(),
                    faq.getDocument() == null ? null : faq.getDocument().getTitle(),
                    faq.getQuestion(), faq.getAnswer(), faq.getKeywords(), faq.getPriority(), faq.isActive(),
                    faq.getCreatedBy().getId(), faq.getCreatedBy().getFullName(),
                    faq.getCreatedAt(), faq.getUpdatedAt());
        }
    }
}
