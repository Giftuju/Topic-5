package com.campus.courseqa.knowledge;

import com.campus.courseqa.common.exception.BadRequestException;
import com.campus.courseqa.common.exception.ForbiddenException;
import com.campus.courseqa.course.Course;
import com.campus.courseqa.course.CourseRepository;
import com.campus.courseqa.faq.Faq;
import com.campus.courseqa.faq.FaqQuestionNormalizer;
import com.campus.courseqa.faq.FaqRepository;
import com.campus.courseqa.knowledge.LowSatisfactionDtos.LowSatisfactionItem;
import com.campus.courseqa.knowledge.LowSatisfactionDtos.LowSatisfactionReport;
import com.campus.courseqa.security.CurrentUser;
import com.campus.courseqa.security.UserPrincipal;
import com.campus.courseqa.user.Role;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * CR-5A (instructor side): "Low-Satisfaction Questions" and conversion to official FAQs.
 *
 * <p>The list contains every question (grouped by course + normalised query) that received at
 * least one "Not helpful" rating from {@link AnswerFeedback}. Scope rules, enforced here and not
 * only in the UI:</p>
 * <ul>
 *   <li><b>INSTRUCTOR</b> — sees only questions recorded with one of their own courses selected.
 *       Questions asked with "All courses" could belong to any course, so they are visible to
 *       administrators only. Asking for another instructor's {@code courseId} is rejected (403);
 *       an unknown course id is rejected with 400 {@code INVALID_COURSE_FILTER}.</li>
 *   <li><b>ADMIN</b> — sees every course and the questions asked without a course filter.</li>
 *   <li><b>STUDENT</b> — no access (403 at the controller and here).</li>
 * </ul>
 *
 * <p>No student identity is exposed: the response contains the question text, the rating counts,
 * the latest optional comment and whether an FAQ with the same normalised question already exists
 * in the same scope. The actual conversion is the normal FAQ creation endpoint
 * ({@code POST /api/faqs}), so all FAQ rules (ownership, validation, duplicate rejection) apply.</p>
 */
@Service
public class LowSatisfactionService {

    private final AnswerFeedbackRepository feedbackRepository;
    private final FaqRepository faqRepository;
    private final CourseRepository courseRepository;
    private final CurrentUser currentUser;

    public LowSatisfactionService(AnswerFeedbackRepository feedbackRepository, FaqRepository faqRepository,
                                  CourseRepository courseRepository, CurrentUser currentUser) {
        this.feedbackRepository = feedbackRepository;
        this.faqRepository = faqRepository;
        this.courseRepository = courseRepository;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public LowSatisfactionReport list(Long courseId) {
        UserPrincipal principal = currentUser.require();
        boolean admin = principal.getRole() == Role.ADMIN;
        if (!admin && principal.getRole() != Role.INSTRUCTOR) {
            throw new ForbiddenException("Only instructors and administrators can view low-satisfaction questions");
        }

        Set<Long> ownCourseIds = admin
                ? Set.of()
                : courseRepository.findByInstructorIdWithDetails(principal.getId()).stream()
                        .map(Course::getId).collect(Collectors.toSet());

        if (courseId != null) {
            if (!courseRepository.existsById(courseId)) {
                throw new BadRequestException("INVALID_COURSE_FILTER", "Selected course does not exist");
            }
            if (!admin && !ownCourseIds.contains(courseId)) {
                throw new ForbiddenException("You can only view low-satisfaction questions for your own courses");
            }
        }

        // Existing official FAQs indexed by (scope, normalised question) for the faqExists flag.
        Map<String, Faq> faqByKey = new HashMap<>();
        for (Faq faq : faqRepository.findAllWithDetails()) {
            Long faqCourseId = faq.getCourse() == null ? null : faq.getCourse().getId();
            faqByKey.putIfAbsent(faqKey(faqCourseId, FaqQuestionNormalizer.normalize(faq.getQuestion())), faq);
        }

        // Repository query is ordered by feedback.updatedAt DESC, so the first row seen for a group
        // is its most recent feedback.
        List<AnswerFeedback> allFeedback = feedbackRepository.findAllWithHistoryAndCourse();
        Map<GroupKey, Group> groups = new LinkedHashMap<>();
        for (AnswerFeedback feedback : allFeedback) {
            QueryHistory history = feedback.getQueryHistory();
            Long entryCourseId = history.getCourse() == null ? null : history.getCourse().getId();
            if (courseId != null && !courseId.equals(entryCourseId)) {
                continue;
            }
            if (!admin && (entryCourseId == null || !ownCourseIds.contains(entryCourseId))) {
                continue; // instructors only see their own courses; "All courses" entries are admin-only
            }
            String normalized = history.getNormalizedQuery() == null ? "" : history.getNormalizedQuery();
            GroupKey key = new GroupKey(entryCourseId, normalized);
            groups.computeIfAbsent(key, k -> new Group(feedback)).add(feedback);
        }

        List<LowSatisfactionItem> items = new ArrayList<>();
        long totalNotHelpful = 0;
        long totalHelpful = 0;
        for (Map.Entry<GroupKey, Group> entry : groups.entrySet()) {
            Group group = entry.getValue();
            if (group.notHelpful == 0) {
                continue; // only questions marked "Not helpful" at least once
            }
            GroupKey key = entry.getKey();
            Faq existingFaq = faqByKey.get(faqKey(key.courseId(), FaqQuestionNormalizer.normalize(group.queryText)));
            totalNotHelpful += group.notHelpful;
            totalHelpful += group.helpful;
            items.add(new LowSatisfactionItem(
                    key.courseId(),
                    group.courseCode,
                    group.courseName,
                    group.queryText,
                    key.normalizedQuery(),
                    suggestedKeywords(key.normalizedQuery()),
                    group.notHelpful,
                    group.helpful,
                    group.lastFeedbackAt,
                    group.latestComment,
                    existingFaq != null,
                    existingFaq == null ? null : existingFaq.getId(),
                    existingFaq == null ? null : existingFaq.getQuestion(),
                    existingFaq != null && existingFaq.isActive()));
        }
        items.sort(Comparator.comparingLong(LowSatisfactionItem::notHelpfulCount).reversed()
                .thenComparing(LowSatisfactionItem::lastFeedbackAt, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(LowSatisfactionItem::queryText, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(item -> item.courseId() == null ? -1L : item.courseId()));
        return new LowSatisfactionReport(items.size(), totalNotHelpful, totalHelpful, List.copyOf(items));
    }

    private static String faqKey(Long courseId, String normalizedQuestion) {
        return (courseId == null ? "general" : courseId) + "|" + normalizedQuestion;
    }

    /** Normalised query terms (already stopword-free) become the prefilled comma-separated keywords. */
    private static String suggestedKeywords(String normalizedQuery) {
        if (normalizedQuery == null || normalizedQuery.isBlank()) {
            return "";
        }
        String joined = String.join(", ", normalizedQuery.trim().split("\\s+"));
        return joined.length() <= 500 ? joined : joined.substring(0, 500);
    }

    private record GroupKey(Long courseId, String normalizedQuery) {
    }

    /** Mutable accumulator for one (course, normalised query) group. */
    private static final class Group {
        final String queryText;
        final String courseCode;
        final String courseName;
        long helpful;
        long notHelpful;
        Instant lastFeedbackAt;
        String latestComment;

        Group(AnswerFeedback latest) {
            QueryHistory history = latest.getQueryHistory();
            this.queryText = history.getQueryText();
            this.courseCode = history.getCourse() == null ? null : history.getCourse().getCode();
            this.courseName = history.getCourse() == null ? history.getCourseNameSnapshot() : history.getCourse().getName();
            this.lastFeedbackAt = latest.getUpdatedAt();
        }

        void add(AnswerFeedback feedback) {
            if (feedback.isHelpful()) {
                helpful++;
            } else {
                notHelpful++;
                if (latestComment == null && feedback.getComment() != null && !feedback.getComment().isBlank()) {
                    latestComment = feedback.getComment();
                }
            }
            if (feedback.getUpdatedAt() != null
                    && (lastFeedbackAt == null || feedback.getUpdatedAt().isAfter(lastFeedbackAt))) {
                lastFeedbackAt = feedback.getUpdatedAt();
            }
        }
    }
}
