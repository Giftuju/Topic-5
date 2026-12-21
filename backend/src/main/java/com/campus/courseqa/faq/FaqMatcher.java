package com.campus.courseqa.faq;

import com.campus.courseqa.knowledge.HighlightService;
import com.campus.courseqa.knowledge.QueryAnalysis;
import com.campus.courseqa.knowledge.QueryAnalyzer;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Matches a student query against active FAQs so that standard answers can be shown first.
 *
 * <p>Both the query and the FAQ question are reduced to content terms (stopwords removed).
 * Let Q = query terms, F = FAQ question terms, M = Q ∩ F.</p>
 * <ul>
 *   <li>precision = |M| / |Q| (how much of the student's query the FAQ covers)</li>
 *   <li>recall = |M| / |F| (how much of the FAQ question the student asked)</li>
 *   <li>f1 = harmonic mean of precision and recall</li>
 * </ul>
 * An FAQ is accepted only when one of these explainable rules holds:
 * <ol>
 *   <li><b>exact</b>: Q and F are the same set → score 1.0;</li>
 *   <li><b>substantial overlap</b>: |M| &ge; 2 and precision &ge; 0.5 and recall &ge; 0.5 → score = f1;</li>
 *   <li><b>single-term query</b>: |Q| = 1, the term is in F and recall &ge; 1/3 (the FAQ question
 *       has at most three content terms) → score = f1;</li>
 *   <li><b>keyword-assisted</b>: at least half of the query terms match either F or the optional
 *       keyword list (synonyms/abbreviations) → score = max(f1, 0.6).</li>
 * </ol>
 * When more than one rule applies, the highest score is kept.
 * The strict thresholds are deliberate: an irrelevant FAQ must never push out relevant
 * document passages. Ties are broken by FAQ priority (higher first), then by id.
 *
 * <p><b>CR-5B scope rule:</b> when a course filter is active ({@code courseId != null}) only
 * active FAQs whose {@code course_id} equals that course are considered. General (course-less)
 * FAQs and other courses' FAQs are never recalled under a course filter, so no cross-course
 * content leaks into the answer. Without a course filter every active FAQ is eligible.</p>
 */
@Component
public class FaqMatcher {

    private static final int MAX_MATCHES = 3;

    private final FaqRepository faqRepository;

    public FaqMatcher(FaqRepository faqRepository) {
        this.faqRepository = faqRepository;
    }

    public record FaqMatch(Faq faq, double score, List<String> matchedTerms) {
    }

    public List<FaqMatch> match(QueryAnalysis analysis, Long courseId) {
        Set<String> queryTerms = new LinkedHashSet<>(analysis.terms());
        List<FaqMatch> matches = new ArrayList<>();

        for (Faq faq : faqRepository.findActiveWithDetails()) {
            if (courseId != null && (faq.getCourse() == null || !faq.getCourse().getId().equals(courseId))) {
                // CR-5B: under a course filter only that course's FAQs may be recalled;
                // general FAQs (no course) and other courses' FAQs are excluded.
                continue;
            }
            List<String> questionTerms = QueryAnalyzer.contentTerms(faq.getQuestion());
            if (questionTerms.isEmpty()) {
                continue;
            }
            Set<String> questionSet = new HashSet<>(questionTerms);
            List<String> matched = queryTerms.stream().filter(questionSet::contains).toList();

            double precision = matched.size() / (double) queryTerms.size();
            double recall = matched.size() / (double) questionSet.size();
            double f1 = (precision + recall) == 0.0 ? 0.0 : 2 * precision * recall / (precision + recall);
            boolean exact = matched.size() == questionSet.size() && queryTerms.size() == questionSet.size();

            List<String> keywordTerms = QueryAnalyzer.contentTerms(faq.getKeywords());
            List<String> keywordMatched = queryTerms.stream()
                    .filter(q -> keywordTerms.stream().anyMatch(k ->
                            HighlightService.tokenMatches(q, k) || HighlightService.tokenMatches(k, q)))
                    .toList();
            boolean keywordHit = !keywordMatched.isEmpty();

            boolean overlapRule = matched.size() >= 2 && precision >= 0.5 && recall >= 0.5;
            // A one-word question such as "deadlock?" should still match an FAQ whose question
            // has at most three content terms ("...a deadlock in a database transaction?").
            boolean singleTermRule = queryTerms.size() == 1 && matched.size() == 1 && recall >= (1.0 / 3.0);
            long effectiveMatches = matched.size() + keywordMatched.size();
            long neededMatches = Math.max(1, (long) Math.ceil(queryTerms.size() * 0.5));
            boolean keywordRule = keywordHit && effectiveMatches >= neededMatches;

            if (!exact && !overlapRule && !singleTermRule && !keywordRule) {
                continue;
            }
            // When several rules apply, the most favourable (highest) score is used.
            double score = 0.0;
            if (exact) {
                score = 1.0;
            }
            if (overlapRule || singleTermRule) {
                score = Math.max(score, f1);
            }
            if (keywordRule) {
                score = Math.max(score, Math.max(0.6, f1));
            }
            matches.add(new FaqMatch(faq, score, matched));
        }

        matches.sort(Comparator.comparingDouble(FaqMatch::score).reversed()
                .thenComparing(match -> match.faq().getPriority(), Comparator.reverseOrder())
                .thenComparing(match -> match.faq().getId()));
        return matches.size() <= MAX_MATCHES ? List.copyOf(matches) : List.copyOf(matches.subList(0, MAX_MATCHES));
    }
}
