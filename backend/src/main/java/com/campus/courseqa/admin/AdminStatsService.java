package com.campus.courseqa.admin;

import com.campus.courseqa.admin.AdminDtos.AdminStatsResponse;
import com.campus.courseqa.admin.AdminDtos.PopularQuery;
import com.campus.courseqa.admin.AdminDtos.RecentDocument;
import com.campus.courseqa.admin.AdminDtos.RecentFeedback;
import com.campus.courseqa.course.CourseCategoryRepository;
import com.campus.courseqa.course.CourseRepository;
import com.campus.courseqa.document.CourseDocument;
import com.campus.courseqa.document.CourseDocumentRepository;
import com.campus.courseqa.document.DocumentStatus;
import com.campus.courseqa.faq.FaqRepository;
import com.campus.courseqa.knowledge.AnswerFeedbackRepository;
import com.campus.courseqa.knowledge.KnowledgeChunkRepository;
import com.campus.courseqa.knowledge.PopularQueryRow;
import com.campus.courseqa.knowledge.QueryHistoryRepository;
import com.campus.courseqa.user.Role;
import com.campus.courseqa.user.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Aggregates the summary statistics shown on the administrator dashboard. */
@Service
public class AdminStatsService {

    private static final int TOP_QUERY_LIMIT = 10;

    private final UserRepository userRepository;
    private final CourseCategoryRepository categoryRepository;
    private final CourseRepository courseRepository;
    private final CourseDocumentRepository documentRepository;
    private final KnowledgeChunkRepository chunkRepository;
    private final FaqRepository faqRepository;
    private final QueryHistoryRepository historyRepository;
    private final AnswerFeedbackRepository feedbackRepository;

    public AdminStatsService(UserRepository userRepository, CourseCategoryRepository categoryRepository,
                             CourseRepository courseRepository, CourseDocumentRepository documentRepository,
                             KnowledgeChunkRepository chunkRepository, FaqRepository faqRepository,
                             QueryHistoryRepository historyRepository, AnswerFeedbackRepository feedbackRepository) {
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.courseRepository = courseRepository;
        this.documentRepository = documentRepository;
        this.chunkRepository = chunkRepository;
        this.faqRepository = faqRepository;
        this.historyRepository = historyRepository;
        this.feedbackRepository = feedbackRepository;
    }

    @Transactional(readOnly = true)
    public AdminStatsResponse getStats() {
        Map<String, Long> usersByRole = new LinkedHashMap<>();
        for (Role role : Role.values()) {
            usersByRole.put(role.name(), userRepository.countByRole(role));
        }

        Map<String, Long> documentsByStatus = new LinkedHashMap<>();
        for (DocumentStatus status : DocumentStatus.values()) {
            documentsByStatus.put(status.name(), documentRepository.countByStatus(status));
        }

        Instant sevenDaysAgo = Instant.now().minus(7, ChronoUnit.DAYS);
        List<PopularQuery> topQueries = historyRepository
                .findPopularQueries(PageRequest.of(0, TOP_QUERY_LIMIT)).stream()
                .map(AdminStatsService::toPopularQuery).toList();
        List<PopularQuery> unanswered = historyRepository
                .findUnansweredQueries(PageRequest.of(0, TOP_QUERY_LIMIT)).stream()
                .map(AdminStatsService::toPopularQuery).toList();
        List<RecentDocument> recentDocuments = documentRepository.findTop5ByOrderByCreatedAtDesc().stream()
                .map(AdminStatsService::toRecentDocument).toList();
        List<RecentFeedback> recentFeedback = feedbackRepository.findTop5ByOrderByUpdatedAtDesc().stream()
                .map(feedback -> new RecentFeedback(feedback.getQueryHistory().getQueryText(),
                        feedback.isHelpful(), feedback.getComment(), feedback.getUpdatedAt()))
                .toList();

        return new AdminStatsResponse(
                userRepository.count(),
                userRepository.findAll().stream().filter(user -> user.isActive()).count(),
                usersByRole,
                categoryRepository.count(),
                courseRepository.count(),
                documentRepository.count(),
                documentsByStatus,
                chunkRepository.count(),
                faqRepository.count(),
                historyRepository.count(),
                historyRepository.countByResultCountAndFaqMatchCount(0, 0),
                historyRepository.countByCreatedAtAfter(sevenDaysAgo),
                topQueries,
                unanswered,
                recentDocuments,
                feedbackRepository.countByHelpful(true),
                feedbackRepository.countByHelpful(false),
                recentFeedback);
    }

    private static PopularQuery toPopularQuery(PopularQueryRow row) {
        return new PopularQuery(row.sampleQuery(), row.total() == null ? 0 : row.total(),
                row.noResultCount() == null ? 0 : row.noResultCount(), row.lastAskedAt());
    }

    private static RecentDocument toRecentDocument(CourseDocument document) {
        return new RecentDocument(document.getId(), document.getTitle(), document.getCourse().getCode(),
                document.getUploadedBy().getFullName(), document.getStatus().name(), document.getChunkCount(),
                document.getCreatedAt());
    }
}
