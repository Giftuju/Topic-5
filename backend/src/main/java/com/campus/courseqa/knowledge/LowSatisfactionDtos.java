package com.campus.courseqa.knowledge;

import java.time.Instant;
import java.util.List;

/**
 * Response bodies of the CR-5A instructor view: "Low-Satisfaction Questions" — questions whose
 * answer was rated "Not helpful" — together with statistics and the FAQ conversion status.
 */
public final class LowSatisfactionDtos {

    private LowSatisfactionDtos() {
    }

    /**
     * @param totalQuestions number of distinct low-satisfaction questions in the requested scope
     * @param totalNotHelpful sum of "Not helpful" ratings on those questions
     * @param totalHelpful sum of "Helpful" ratings on the same questions
     * @param items questions that have at least one "Not helpful" rating, ordered by most
     *              not-helpful ratings first, then most recent feedback
     */
    public record LowSatisfactionReport(
            long totalQuestions,
            long totalNotHelpful,
            long totalHelpful,
            List<LowSatisfactionItem> items
    ) {
    }

    /**
     * One aggregated question (grouped by course + normalised query).
     * Contains no student identity — only the question, counts, the latest optional comment and the
     * conversion status.
     *
     * @param courseId course filter recorded on the question, or null for questions asked with
     *                 "All courses" (visible to administrators only)
     * @param suggestedKeywords the normalised query terms joined by commas — prefilled into the
     *                          FAQ form's keywords field
     * @param latestComment latest non-blank comment attached to a "Not helpful" rating, or null
     * @param faqExists whether an official FAQ with the same normalised question already exists in
     *                  the same scope (the course, or general)
     */
    public record LowSatisfactionItem(
            Long courseId,
            String courseCode,
            String courseName,
            String queryText,
            String normalizedQuery,
            String suggestedKeywords,
            long notHelpfulCount,
            long helpfulCount,
            Instant lastFeedbackAt,
            String latestComment,
            boolean faqExists,
            Long faqId,
            String faqQuestion,
            boolean faqActive
    ) {
    }
}
