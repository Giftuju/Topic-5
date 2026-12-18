package com.campus.courseqa.admin;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Response bodies for the administrator dashboard. */
public final class AdminDtos {

    private AdminDtos() {
    }

    public record PopularQuery(String query, long total, long noResultCount, Instant lastAskedAt) {
    }

    public record RecentDocument(Long id, String title, String courseCode, String uploaderName,
                                 String status, int chunkCount, Instant createdAt) {
    }

    public record AdminStatsResponse(
            long totalUsers,
            long activeUsers,
            Map<String, Long> usersByRole,
            long categories,
            long courses,
            long documents,
            Map<String, Long> documentsByStatus,
            long chunks,
            long faqs,
            long totalQueries,
            long noResultQueries,
            long queriesLast7Days,
            List<PopularQuery> topQueries,
            List<PopularQuery> unansweredQueries,
            List<RecentDocument> recentDocuments
    ) {
    }
}
