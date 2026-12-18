package com.campus.courseqa.knowledge;

import com.campus.courseqa.common.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QueryAnalyzerTest {

    private final QueryAnalyzer analyzer = new QueryAnalyzer();

    @Test
    void removesStopwordsAndPunctuationFromNaturalLanguageQuestion() {
        QueryAnalysis analysis = analyzer.analyze("What is database normalization?");

        assertEquals(List.of("database", "normalization"), analysis.terms());
        assertEquals("database normalization", analysis.normalizedQuery());
        assertEquals("What is database normalization?", analysis.rawQuery());
        assertEquals("database* normalization*", analysis.booleanQuery());
        assertTrue(analysis.shortTerms().isEmpty());
    }

    @Test
    void separatesShortTermsFromFullTextTerms() {
        QueryAnalysis analysis = analyzer.analyze("AI and DB systems");

        assertEquals(List.of("ai", "db", "systems"), analysis.terms());
        assertEquals(List.of("systems"), analysis.fullTextTerms());
        assertEquals(List.of("ai", "db"), analysis.shortTerms());
        assertEquals("systems*", analysis.booleanQuery());
        assertEquals("ai", analysis.likeTerm()); // longest short term (first on a tie)
    }

    @Test
    void stripsQueryOperatorsAndSqlCharactersFromTerms() {
        QueryAnalysis analysis = analyzer.analyze("normalization + - * \" ( ) ; DROP TABLE users --");

        // Only letters/digits survive tokenisation, so no boolean operator can reach MySQL.
        assertTrue(analysis.terms().contains("normalization"));
        for (String term : analysis.terms()) {
            assertTrue(term.matches("[a-z0-9]+"), "unexpected character in term: " + term);
        }
        for (String part : analysis.booleanQuery().split(" ")) {
            assertTrue(part.matches("[a-z0-9]+\\*"), "unsafe boolean part: " + part);
        }
    }

    @Test
    void removesDuplicateTermsAndKeepsOrder() {
        QueryAnalysis analysis = analyzer.analyze("index index tree-index index");

        assertEquals(List.of("index", "tree"), analysis.terms());
    }

    @Test
    void capsTheNumberOfTerms() {
        String query = "alpha bravo charlie delta echo foxtrot golf hotel india juliet kilo lima mike november";
        QueryAnalysis analysis = analyzer.analyze(query);

        assertEquals(QueryAnalyzer.MAX_TERMS, analysis.terms().size());
        assertFalse(analysis.terms().contains("mike"));
    }

    @Test
    void rejectsBlankQueries() {
        BadRequestException ex = assertThrows(BadRequestException.class, () -> analyzer.analyze("   "));
        assertEquals("EMPTY_QUERY", ex.getCode());
        assertThrows(BadRequestException.class, () -> analyzer.analyze(null));
    }

    @Test
    void rejectsQueriesWithOnlyStopwordsOrSymbols() {
        BadRequestException ex = assertThrows(BadRequestException.class, () -> analyzer.analyze("what is the of and ???"));
        assertEquals("NO_SEARCHABLE_TERMS", ex.getCode());
    }

    @Test
    void rejectsQueriesLongerThan500Characters() {
        BadRequestException ex = assertThrows(BadRequestException.class, () -> analyzer.analyze("a".repeat(501)));
        assertEquals("QUERY_TOO_LONG", ex.getCode());
    }
}
