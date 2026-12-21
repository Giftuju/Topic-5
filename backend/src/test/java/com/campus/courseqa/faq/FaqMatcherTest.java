package com.campus.courseqa.faq;

import com.campus.courseqa.course.Course;
import com.campus.courseqa.faq.FaqMatcher.FaqMatch;
import com.campus.courseqa.knowledge.QueryAnalysis;
import com.campus.courseqa.knowledge.QueryAnalyzer;
import com.campus.courseqa.user.Role;
import com.campus.courseqa.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FaqMatcherTest {

    private FaqRepository faqRepository;
    private FaqMatcher matcher;
    private final QueryAnalyzer analyzer = new QueryAnalyzer();
    private User creator;

    @BeforeEach
    void setUp() {
        faqRepository = mock(FaqRepository.class);
        matcher = new FaqMatcher(faqRepository);
        creator = new User("instructor1", "i1@campus.edu", "hash", "Instructor One", Role.INSTRUCTOR);
    }

    @Test
    void exactQuestionMatchScoresOne() {
        Faq normalization = faq(1L, 10L, "What is database normalization?",
                "Normalization organises tables.", "normalisation, 1NF, 2NF", 10, true);
        when(faqRepository.findActiveWithDetails()).thenReturn(List.of(normalization));

        List<FaqMatch> matches = matcher.match(analyzer.analyze("What is database normalization?"), null);

        assertEquals(1, matches.size());
        assertEquals(1L, matches.get(0).faq().getId());
        assertEquals(1.0, matches.get(0).score(), 0.0001);
    }

    @Test
    void irrelevantFaqIsNotReturned() {
        Faq testing = faq(3L, 20L, "What is the difference between verification and validation in software testing?",
                "Verification checks the specification.", null, 8, true);
        when(faqRepository.findActiveWithDetails()).thenReturn(List.of(testing));

        List<FaqMatch> matches = matcher.match(analyzer.analyze("What is database normalization?"), null);

        assertTrue(matches.isEmpty());
    }

    @Test
    void substantialOverlapIsAcceptedWithF1Score() {
        Faq keys = faq(2L, 10L, "What is the difference between a primary key and a foreign key?",
                "A primary key identifies a row.", null, 8, true);
        when(faqRepository.findActiveWithDetails()).thenReturn(List.of(keys));

        List<FaqMatch> matches = matcher.match(analyzer.analyze("explain primary key"), null);

        assertEquals(1, matches.size());
        // matched = 2 of Q=2 -> precision 1.0; 2 of F=4 -> recall 0.5; F1 = 2*1*0.5/1.5 = 0.6667
        assertEquals(0.6667, matches.get(0).score(), 0.0005);
    }

    @Test
    void singleTermQueryMatchesWhenRecallIsAtLeastHalf() {
        Faq normalization = faq(1L, 10L, "What is database normalization?", "Answer.", null, 10, true);
        when(faqRepository.findActiveWithDetails()).thenReturn(List.of(normalization));

        List<FaqMatch> matches = matcher.match(analyzer.analyze("normalization"), null);

        assertEquals(1, matches.size());
        assertEquals(0.6667, matches.get(0).score(), 0.0005);
    }

    @Test
    void keywordAssistedMatchAcceptsAbbreviations() {
        Faq normalization = faq(1L, 10L, "What is database normalization?", "Answer.",
                "normalisation, 1NF, 2NF, 3NF, BCNF", 10, true);
        when(faqRepository.findActiveWithDetails()).thenReturn(List.of(normalization));

        List<FaqMatch> matches = matcher.match(analyzer.analyze("what is 1NF"), null);

        assertEquals(1, matches.size());
        assertTrue(matches.get(0).score() >= 0.6);
    }

    @Test
    void faqOfAnotherCourseIsExcludedByCourseFilter() {
        Faq otherCourse = faq(4L, 30L, "What is a deadlock in an operating system?", "Answer.", null, 8, true);
        Faq ownCourse = faq(9L, 10L, "What is a deadlock in a database transaction?", "Answer.", null, 6, true);
        when(faqRepository.findActiveWithDetails()).thenReturn(List.of(otherCourse, ownCourse));

        List<FaqMatch> matches = matcher.match(analyzer.analyze("What is a deadlock?"), 10L);

        assertEquals(1, matches.size());
        assertEquals(9L, matches.get(0).faq().getId());
    }

    @Test
    void generalFaqIsExcludedByACourseFilterAndMatchedWithoutOne() {
        Faq general = faq(5L, null, "How do I search the course materials?", "Open the search page.", null, 5, true);
        when(faqRepository.findActiveWithDetails()).thenReturn(List.of(general));

        // CR-5B (official wording): under a course filter only that course's FAQs may be recalled.
        List<FaqMatch> filtered = matcher.match(analyzer.analyze("how to search course materials"), 10L);
        assertTrue(filtered.isEmpty(), "a general FAQ must not be recalled when a course filter is active");

        // Without a course filter every active FAQ, including general ones, is eligible.
        List<FaqMatch> unfiltered = matcher.match(analyzer.analyze("how to search course materials"), null);
        assertEquals(1, unfiltered.size());
        assertEquals(5L, unfiltered.get(0).faq().getId());
    }

    @Test
    void higherPriorityWinsWhenScoresAreEqual() {
        Faq low = faq(1L, 10L, "What is a deadlock?", "Low priority answer.", null, 1, true);
        Faq high = faq(2L, 10L, "Explain deadlock", "High priority answer.", null, 9, true);
        when(faqRepository.findActiveWithDetails()).thenReturn(List.of(low, high));

        List<FaqMatch> matches = matcher.match(analyzer.analyze("what is deadlock"), null);

        assertEquals(2, matches.size());
        assertEquals(2L, matches.get(0).faq().getId());
        assertEquals(1L, matches.get(1).faq().getId());
    }

    @Test
    void returnsAtMostThreeMatchesSortedByScore() {
        List<Faq> faqs = List.of(
                faq(1L, 10L, "What is a database index?", "A.", null, 0, true),
                faq(2L, 10L, "What is a database schema?", "B.", null, 0, true),
                faq(3L, 10L, "What is a database transaction?", "C.", null, 0, true),
                faq(4L, 10L, "What is a database view?", "D.", null, 0, true));
        when(faqRepository.findActiveWithDetails()).thenReturn(faqs);

        List<FaqMatch> matches = matcher.match(analyzer.analyze("what is a database"), null);

        assertEquals(3, matches.size());
        assertFalse(matches.stream().anyMatch(match -> match.faq().getId() == 4L));
    }

    private Faq faq(Long id, Long courseId, String question, String answer, String keywords, int priority, boolean active) {
        Course course = null;
        if (courseId != null) {
            course = new Course("CS" + courseId, "Course " + courseId, null, null, creator);
            ReflectionTestUtils.setField(course, "id", courseId);
        }
        Faq faq = new Faq(course, null, question, answer, keywords, priority, active, creator);
        ReflectionTestUtils.setField(faq, "id", id);
        return faq;
    }

    @Test
    void queryAnalysisIsReusableAcrossCalls() {
        QueryAnalysis analysis = analyzer.analyze("What is a deadlock?");
        when(faqRepository.findActiveWithDetails()).thenReturn(List.of());
        assertTrue(matcher.match(analysis, null).isEmpty());
    }
}
