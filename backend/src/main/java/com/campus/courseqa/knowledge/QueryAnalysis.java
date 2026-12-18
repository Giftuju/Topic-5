package com.campus.courseqa.knowledge;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Result of analysing a student's raw query.
 *
 * @param rawQuery        the query exactly as typed (trimmed)
 * @param normalizedQuery lower-case content terms joined by spaces — used as the grouping key for analytics
 * @param terms           distinct meaningful terms in their original order (stopwords removed)
 * @param fullTextTerms   terms long enough (>= 3 chars) to exist in MySQL's FULLTEXT index
 * @param shortTerms      terms shorter than 3 chars (MySQL ignores them), handled by the fallback/Java matcher
 */
public record QueryAnalysis(
        String rawQuery,
        String normalizedQuery,
        List<String> terms,
        List<String> fullTextTerms,
        List<String> shortTerms
) {
    public boolean hasFullTextTerms() {
        return !fullTextTerms.isEmpty();
    }

    /** BOOLEAN MODE query for MySQL: each sanitised term followed by '*' for prefix matching. */
    public String booleanQuery() {
        return fullTextTerms.stream().map(term -> term + "*").collect(Collectors.joining(" "));
    }

    /** Longest short term, used for the LIKE fallback scan. */
    public String likeTerm() {
        return shortTerms.stream().max(Comparator.comparingInt(String::length)).orElse(null);
    }
}
