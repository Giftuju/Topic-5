package com.campus.courseqa.knowledge;

import java.time.Instant;

/**
 * Aggregated statistics about one distinct normalised query (used by the admin dashboard).
 * Built directly by a JPQL constructor expression in QueryHistoryRepository.
 */
public record PopularQueryRow(
        String normalizedQuery,
        String sampleQuery,
        Long total,
        Long noResultCount,
        Instant lastAskedAt
) {
}
