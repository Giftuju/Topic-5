package com.campus.courseqa.knowledge;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/** Request and response bodies for CR-5A (Answer Feedback). */
public final class FeedbackDtos {

    private FeedbackDtos() {
    }

    public record FeedbackRequest(
            @NotNull(message = "Please choose helpful or not helpful")
            Boolean helpful,

            @Size(max = 500, message = "Comment must be at most 500 characters")
            String comment
    ) {
    }

    public record FeedbackResponse(
            Long id,
            Long queryHistoryId,
            boolean helpful,
            String comment,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static FeedbackResponse from(AnswerFeedback feedback) {
            return new FeedbackResponse(
                    feedback.getId(),
                    feedback.getQueryHistory().getId(),
                    feedback.isHelpful(),
                    feedback.getComment(),
                    feedback.getCreatedAt(),
                    feedback.getUpdatedAt());
        }
    }
}
