package com.campus.courseqa.knowledge;

import com.campus.courseqa.common.PageResponse;
import com.campus.courseqa.common.exception.BadRequestException;
import com.campus.courseqa.common.exception.ForbiddenException;
import com.campus.courseqa.common.exception.NotFoundException;
import com.campus.courseqa.course.CourseRepository;
import com.campus.courseqa.knowledge.FeedbackDtos.FeedbackRequest;
import com.campus.courseqa.knowledge.FeedbackDtos.FeedbackResponse;
import com.campus.courseqa.knowledge.HistoryDtos.HistoryDetail;
import com.campus.courseqa.knowledge.HistoryDtos.HistoryPassage;
import com.campus.courseqa.knowledge.HistoryDtos.HistorySummary;
import com.campus.courseqa.knowledge.HistoryDtos.TopFaqSnapshot;
import com.campus.courseqa.security.CurrentUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Personal query history. Every method is limited to the signed-in user's own records:
 * reading or deleting somebody else's history entry is rejected with 403.
 * Stored snapshots keep history readable after documents are edited or deleted;
 * sourceAvailable=false marks passages whose original document no longer exists.
 */
@Service
public class HistoryService {

    private final QueryHistoryRepository historyRepository;
    private final QueryResultPassageRepository passageRepository;
    private final AnswerFeedbackRepository feedbackRepository;
    private final CourseRepository courseRepository;
    private final HighlightService highlightService;
    private final CurrentUser currentUser;

    public HistoryService(QueryHistoryRepository historyRepository, QueryResultPassageRepository passageRepository,
                          AnswerFeedbackRepository feedbackRepository, CourseRepository courseRepository,
                          HighlightService highlightService, CurrentUser currentUser) {
        this.historyRepository = historyRepository;
        this.passageRepository = passageRepository;
        this.feedbackRepository = feedbackRepository;
        this.courseRepository = courseRepository;
        this.highlightService = highlightService;
        this.currentUser = currentUser;
    }

    /**
     * Own history, newest first. CR-5B: when {@code courseId} is given, only entries that were
     * searched with that course filter are returned (an unknown course id is rejected with 400).
     */
    @Transactional(readOnly = true)
    public PageResponse<HistorySummary> listMine(int page, int size, Long courseId) {
        Long userId = currentUser.id();
        if (courseId != null && !courseRepository.existsById(courseId)) {
            throw new BadRequestException("INVALID_COURSE_FILTER", "Selected course does not exist");
        }
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);
        PageRequest pageable = PageRequest.of(safePage, safeSize);
        Page<QueryHistory> result = courseId == null
                ? historyRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable)
                : historyRepository.findByUserIdAndCourseIdOrderByCreatedAtDesc(userId, courseId, pageable);

        List<Long> historyIds = result.getContent().stream().map(QueryHistory::getId).toList();
        Map<Long, Boolean> feedbackByHistory = historyIds.isEmpty() ? Map.of()
                : feedbackRepository.findByQueryHistoryIdIn(historyIds).stream()
                        .collect(Collectors.toMap(f -> f.getQueryHistory().getId(), AnswerFeedback::isHelpful));

        return PageResponse.from(result, history -> new HistorySummary(
                history.getId(), history.getQueryText(), history.getCourseNameSnapshot(),
                history.getResultCount(), history.getFaqMatchCount(), history.getTopFaqQuestion(),
                feedbackByHistory.get(history.getId()), history.getDurationMs(), history.getCreatedAt()));
    }

    @Transactional(readOnly = true)
    public HistoryDetail getMine(Long id) {
        QueryHistory history = findOwned(id);
        List<QueryResultPassage> passages = passageRepository.findByQueryHistoryIdOrderByRankPositionAsc(history.getId());

        TopFaqSnapshot topFaq = null;
        if (history.getTopFaqQuestion() != null) {
            topFaq = new TopFaqSnapshot(
                    history.getTopFaq() == null ? null : history.getTopFaq().getId(),
                    history.getTopFaqQuestion(),
                    history.getTopFaqAnswer(),
                    history.getTopFaq() != null);
        }

        List<HistoryPassage> passageDtos = passages.stream().map(passage -> {
            List<String> matchedTerms = passage.getMatchedTerms() == null || passage.getMatchedTerms().isBlank()
                    ? List.of()
                    : Arrays.stream(passage.getMatchedTerms().split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
            List<HighlightRange> highlights = highlightService.analyzeMatch(passage.getPassageText(), matchedTerms).ranges();
            return new HistoryPassage(
                    passage.getRankPosition(),
                    passage.getChunk() == null ? null : passage.getChunk().getId(),
                    passage.getDocument() == null ? null : passage.getDocument().getId(),
                    passage.getDocumentTitleSnapshot(),
                    passage.getCourseCodeSnapshot(),
                    passage.getSectionTitleSnapshot(),
                    passage.getPageStartSnapshot(),
                    passage.getPageEndSnapshot(),
                    passage.getChunkIndexSnapshot(),
                    passage.getPassageText(),
                    highlights,
                    matchedTerms,
                    passage.getScore(),
                    passage.getDocument() != null);
        }).toList();

        FeedbackResponse feedback = feedbackRepository.findByQueryHistoryId(history.getId())
                .map(FeedbackResponse::from)
                .orElse(null);

        return new HistoryDetail(
                history.getId(), history.getQueryText(), history.getNormalizedQuery(),
                history.getCourse() == null ? null : history.getCourse().getId(),
                history.getCourseNameSnapshot(), history.getResultCount(), history.getFaqMatchCount(),
                topFaq, history.getDurationMs(), history.getCreatedAt(), passageDtos, feedback);
    }

    /**
     * CR-5A: record (or replace) the signed-in student's feedback for one of their own history
     * entries. Only the owner may give feedback; another user gets 403, an unknown id gets 404.
     */
    @Transactional
    public FeedbackResponse submitFeedback(Long historyId, FeedbackRequest request) {
        QueryHistory history = findOwned(historyId);
        String comment = trimToNull(request.comment());
        AnswerFeedback feedback = feedbackRepository.findByQueryHistoryId(historyId).orElse(null);
        if (feedback == null) {
            feedback = new AnswerFeedback(history, history.getUser(), request.helpful(), comment);
        } else {
            feedback.setHelpful(request.helpful());
            feedback.setComment(comment);
        }
        // saveAndFlush runs the @PreUpdate callback now, so the response carries the new updatedAt.
        return FeedbackResponse.from(feedbackRepository.saveAndFlush(feedback));
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    @Transactional
    public void deleteMine(Long id) {
        QueryHistory history = findOwned(id);
        // Passages are removed by the database (ON DELETE CASCADE).
        historyRepository.delete(history);
    }

    private QueryHistory findOwned(Long id) {
        Long userId = currentUser.id();
        QueryHistory history = historyRepository.findWithDetailsById(id)
                .orElseThrow(() -> new NotFoundException("Query history entry not found"));
        if (!history.getUser().getId().equals(userId)) {
            throw new ForbiddenException("You can only view your own query history");
        }
        return history;
    }
}
