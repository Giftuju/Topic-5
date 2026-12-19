package com.campus.courseqa.knowledge;

import com.campus.courseqa.knowledge.HighlightService.MatchAnalysis;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HighlightServiceTest {

    private final HighlightService service = new HighlightService();

    @Test
    void findsTermsWithPrefixMatchingAndCorrectOffsets() {
        String text = "Database normalization reduces redundancy; normalized tables help.";
        MatchAnalysis match = service.analyzeMatch(text, List.of("database", "normaliz"));

        assertEquals(Set.of("database", "normaliz"), match.matchedTerms());
        assertEquals(3, match.ranges().size());
        HighlightRange first = match.ranges().get(0);
        assertEquals("Database", text.substring(first.start(), first.end()));
        HighlightRange second = match.ranges().get(1);
        assertEquals("normalization", text.substring(second.start(), second.end()));
        HighlightRange third = match.ranges().get(2);
        assertEquals("normalized", text.substring(third.start(), third.end()));
    }

    @Test
    void prefersTheLongestMatchingTermForOneToken() {
        MatchAnalysis match = service.analyzeMatch("Database normalization matters", List.of("data", "database"));

        assertEquals(1, match.ranges().size());
        assertEquals("database", match.ranges().get(0).term());
        assertEquals("Database", "Database normalization matters".substring(match.ranges().get(0).start(), match.ranges().get(0).end()));
        assertEquals(Set.of("data", "database"), match.matchedTerms());
    }

    @Test
    void shortTermsMustMatchWholeWords() {
        assertTrue(HighlightService.tokenMatches("ai", "ai"));
        assertFalse(HighlightService.tokenMatches("ai", "maintain"));
        assertFalse(HighlightService.tokenMatches("ai", "chain"));
        assertTrue(HighlightService.tokenMatches("normalize", "normalized"));
        assertFalse(HighlightService.tokenMatches("normalization", "normalized"));
    }

    @Test
    void phraseScoreCountsAdjacentQueryTermsInOrder() {
        assertEquals(1.0, service.phraseScore("Database normalization removes anomalies.", List.of("database", "normalization")), 0.0001);
        assertEquals(0.0, service.phraseScore("Normalization of a database removes anomalies.", List.of("database", "normalization")), 0.0001);
        assertEquals(0.5, service.phraseScore("Database design uses normalization rules.", List.of("database", "normalization", "rules")), 0.0001);
        assertEquals(1.0, service.phraseScore("anything", List.of("single")), 0.0001);
        assertEquals(0.0, service.phraseScore("", List.of("a", "b")), 0.0001);
    }

    @Test
    void handlesNullAndEmptyInputs() {
        assertTrue(service.analyzeMatch(null, List.of("term")).ranges().isEmpty());
        assertTrue(service.analyzeMatch("text", List.of()).ranges().isEmpty());
        assertTrue(service.analyzeMatch("", List.of("term")).matchedTerms().isEmpty());
    }

    @Test
    void isCaseInsensitive() {
        MatchAnalysis match = service.analyzeMatch("DEADLOCK and Deadlocks", List.of("deadlock"));
        assertEquals(2, match.ranges().size());
    }

    @Test
    void matchedTermsFollowQueryTermOrderRegardlessOfTextOrder() {
        // Text mentions normalization first, but the API must report matched terms in query order.
        MatchAnalysis match = service.analyzeMatch(
                "Normalization of a database removes anomalies.", List.of("database", "normalization"));

        assertEquals(List.of("database", "normalization"), List.copyOf(match.matchedTerms()));
    }
}
