package com.campus.courseqa.knowledge;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Request and response bodies for knowledge search / Q&A. */
public final class SearchDtos {

    private SearchDtos() {
    }

    public record SearchRequest(
            @NotBlank(message = "Query must not be empty")
            @Size(max = 500, message = "Query must be at most 500 characters")
            String query,

            Long courseId
    ) {
    }

    public record ScoreBreakdown(double fullText, double coverage, double phrase, double section) {
    }

    public record PassageResult(
            int rank,
            Long chunkId,
            Long documentId,
            String documentTitle,
            Long courseId,
            String courseCode,
            String courseName,
            String sectionTitle,
            Integer pageStart,
            Integer pageEnd,
            Integer chunkIndex,
            String content,
            List<HighlightRange> highlights,
            double score,
            ScoreBreakdown breakdown,
            List<String> matchedTerms,
            boolean sourceAvailable
    ) {
    }

    public record FaqMatchResult(
            Long id,
            String question,
            String answer,
            double score,
            Long courseId,
            String courseName,
            Long documentId,
            String documentTitle,
            List<String> matchedTerms
    ) {
    }

    public record SearchResponse(
            String query,
            String normalizedQuery,
            List<String> terms,
            List<FaqMatchResult> faqMatches,
            List<PassageResult> passages,
            int totalPassages,
            String answerMode,
            Long historyId,
            int durationMs
    ) {
    }
}
