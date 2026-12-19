package com.campus.courseqa.knowledge;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Word-level matching, keyword highlighting and phrase-proximity scoring.
 *
 * <p>Matching rule for a query term against a word token of the passage:
 * <ul>
 *   <li>terms of 3+ characters match by prefix (mirroring MySQL's {@code term*}), e.g.
 *       "normaliz" or "normalization" style prefixes; the word "databases" matches "database";</li>
 *   <li>terms shorter than 3 characters must equal the whole word (e.g. "ai" never matches
 *       "maintain").</li>
 * </ul>
 */
@Component
public class HighlightService {

    private static final Pattern TOKEN = Pattern.compile("[\\p{L}\\p{N}]+");

    /** Result of matching query terms against one piece of text. */
    public record MatchAnalysis(Set<String> matchedTerms, List<HighlightRange> ranges) {
        public static MatchAnalysis empty() {
            return new MatchAnalysis(Set.of(), List.of());
        }
    }

    /** Finds which query terms occur in the text and where (for highlighting). */
    public MatchAnalysis analyzeMatch(String text, List<String> terms) {
        if (text == null || text.isEmpty() || terms == null || terms.isEmpty()) {
            return MatchAnalysis.empty();
        }
        List<TokenSpan> tokens = tokenize(text);
        Set<String> matched = new LinkedHashSet<>();
        List<HighlightRange> ranges = new ArrayList<>();
        for (TokenSpan span : tokens) {
            String bestTerm = null;
            for (String term : terms) {
                if (tokenMatches(term, span.lower())) {
                    matched.add(term);
                    if (bestTerm == null || term.length() > bestTerm.length()) {
                        bestTerm = term;
                    }
                }
            }
            if (bestTerm != null) {
                ranges.add(new HighlightRange(span.start(), span.end(), bestTerm));
            }
        }
        // Return matched terms in query-term order (deterministic) instead of token order.
        Set<String> ordered = new LinkedHashSet<>();
        for (String term : terms) {
            if (matched.contains(term)) {
                ordered.add(term);
            }
        }
        return new MatchAnalysis(Collections.unmodifiableSet(ordered), List.copyOf(ranges));
    }

    /**
     * Phrase-proximity score in [0, 1]: the fraction of adjacent query-term pairs
     * (term[i], term[i+1]) that appear as adjacent words in the passage, in the same order.
     * A single-term query has no pairs to measure, so it scores 1.0.
     */
    public double phraseScore(String text, List<String> terms) {
        if (terms == null || terms.size() < 2) {
            return 1.0;
        }
        if (text == null || text.isEmpty()) {
            return 0.0;
        }
        List<String> tokens = tokenize(text).stream().map(TokenSpan::lower).toList();
        int matchedPairs = 0;
        int totalPairs = terms.size() - 1;
        for (int i = 0; i < totalPairs; i++) {
            String first = terms.get(i);
            String second = terms.get(i + 1);
            for (int j = 0; j < tokens.size() - 1; j++) {
                if (tokenMatches(first, tokens.get(j)) && tokenMatches(second, tokens.get(j + 1))) {
                    matchedPairs++;
                    break;
                }
            }
        }
        return (double) matchedPairs / totalPairs;
    }

    /** Does a lower-case query term match one lower-case word token? */
    public static boolean tokenMatches(String term, String lowerToken) {
        if (term == null || lowerToken == null || term.isEmpty() || lowerToken.isEmpty()) {
            return false;
        }
        return term.length() >= QueryAnalyzer.MIN_FULLTEXT_TERM_LENGTH
                ? lowerToken.startsWith(term)
                : lowerToken.equals(term);
    }

    private List<TokenSpan> tokenize(String text) {
        List<TokenSpan> tokens = new ArrayList<>();
        Matcher matcher = TOKEN.matcher(text);
        while (matcher.find()) {
            tokens.add(new TokenSpan(matcher.start(), matcher.end(), matcher.group().toLowerCase(Locale.ROOT)));
        }
        return tokens;
    }

    private record TokenSpan(int start, int end, String lower) {
    }
}
