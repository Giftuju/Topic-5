package com.campus.courseqa.knowledge;

import java.time.Instant;
import java.util.List;

/** Response bodies for a student's personal query history. */
public final class HistoryDtos {

    private HistoryDtos() {
    }

    public record HistorySummary(
            Long id,
            String queryText,
            String courseName,
            int resultCount,
            int faqMatchCount,
            String topFaqQuestion,
            Boolean feedbackHelpful,
            int durationMs,
            Instant createdAt
    ) {
    }

    public record TopFaqSnapshot(Long faqId, String question, String answer, boolean faqStillExists) {
    }

    public record HistoryPassage(
            int rank,
            Long chunkId,
            Long documentId,
            String documentTitle,
            String courseCode,
            String sectionTitle,
            Integer pageStart,
            Integer pageEnd,
            Integer chunkIndex,
            String passageText,
            List<HighlightRange> highlights,
            List<String> matchedTerms,
            double score,
            boolean sourceAvailable
    ) {
    }

    public record HistoryDetail(
            Long id,
            String queryText,
            String normalizedQuery,
            Long courseId,
            String courseName,
            int resultCount,
            int faqMatchCount,
            TopFaqSnapshot topFaq,
            int durationMs,
            Instant createdAt,
            List<HistoryPassage> passages,
            FeedbackDtos.FeedbackResponse feedback
    ) {
    }
}
