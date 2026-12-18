package com.campus.courseqa.knowledge;

import com.campus.courseqa.knowledge.PassageRanker.ScoredPassage;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PassageRankerTest {

    private final PassageRanker ranker = new PassageRanker(new HighlightService());
    private final QueryAnalyzer analyzer = new QueryAnalyzer();

    @Test
    void appliesTheDocumentedWeightedFormula() {
        QueryAnalysis analysis = analyzer.analyze("database normalization");
        ChunkSearchRow best = row(1, 10, "Database normalization removes redundancy.", null, 1.0);
        ChunkSearchRow weaker = row(2, 10, "A database stores tables.", "Normalization", 0.5);

        List<ScoredPassage> result = ranker.rank(List.of(weaker, best), analysis, 5);

        assertEquals(2, result.size());
        ScoredPassage first = result.get(0);
        assertEquals(1L, first.row().getChunkId());
        // 100 * (0.45*1.0 + 0.30*1.0 + 0.15*1.0 + 0.10*0.0) = 90
        assertEquals(90.0, first.score(), 0.0001);
        assertEquals(1.0, first.breakdown().fullText());
        assertEquals(1.0, first.breakdown().coverage());
        assertEquals(1.0, first.breakdown().phrase());
        assertEquals(0.0, first.breakdown().section());

        ScoredPassage second = result.get(1);
        assertEquals(2L, second.row().getChunkId());
        // 100 * (0.45*0.5 + 0.30*0.5 + 0.15*0.0 + 0.10*0.5) = 22.5 + 15 + 0 + 5 = 42.5
        assertEquals(42.5, second.score(), 0.0001);
        assertEquals(0.5, second.breakdown().coverage());
        assertEquals(0.5, second.breakdown().section());
    }

    @Test
    void likeFallbackRescalesRemainingWeightsAndDropsFalsePositives() {
        QueryAnalysis analysis = analyzer.analyze("AI");
        ChunkSearchRow real = row(1, 10, "AI systems learn from data.", null, 0.0);
        ChunkSearchRow falsePositive = row(2, 10, "maintain the chain carefully", null, 0.0);

        List<ScoredPassage> result = ranker.rank(List.of(falsePositive, real), analysis, 5);

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).row().getChunkId());
        // 100 * (0.30*1 + 0.15*1 + 0.10*0) / (0.30 + 0.15 + 0.10) = 45 / 0.55 = 81.818...
        assertEquals(81.8182, result.get(0).score(), 0.001);
        assertTrue(result.get(0).highlights().stream().allMatch(h -> h.term().equals("ai")));
    }

    @Test
    void returnsAtMostMaxResults() {
        QueryAnalysis analysis = analyzer.analyze("index");
        List<ChunkSearchRow> candidates = List.of(
                row(1, 10, "an index speeds up reads", null, 1.0),
                row(2, 10, "another index entry", null, 0.9),
                row(3, 10, "third index mention", null, 0.8));

        assertEquals(2, ranker.rank(candidates, analysis, 2).size());
        assertEquals(3, ranker.rank(candidates, analysis, 5).size()); // never more than the candidates available
    }

    @Test
    void returnsEmptyListForNoCandidates() {
        assertTrue(ranker.rank(List.of(), analyzer.analyze("index"), 5).isEmpty());
        assertFalse(ranker.rank(null, analyzer.analyze("index"), 5).iterator().hasNext());
    }

    @Test
    void coverageBreaksTiesBetweenEqualScores() {
        // Same full-text score, same phrase/section, different coverage: "database" alone vs both terms.
        QueryAnalysis analysis = analyzer.analyze("database normalization");
        ChunkSearchRow twoTerms = row(1, 10, "normalization database", null, 1.0);
        ChunkSearchRow oneTerm = row(2, 10, "database only here", null, 1.0);

        List<ScoredPassage> result = ranker.rank(List.of(oneTerm, twoTerms), analysis, 5);

        assertEquals(1L, result.get(0).row().getChunkId());
        assertTrue(result.get(0).score() > result.get(1).score());
    }

    private static ChunkSearchRow row(long chunkId, long documentId, String content, String section, double ftScore) {
        return new ChunkSearchRow() {
            public Long getChunkId() { return chunkId; }
            public Long getDocumentId() { return documentId; }
            public String getDocumentTitle() { return "Test Document"; }
            public Long getCourseId() { return 1L; }
            public String getCourseCode() { return "CS101"; }
            public String getCourseName() { return "Test Course"; }
            public String getSectionTitle() { return section; }
            public Integer getPageStart() { return null; }
            public Integer getPageEnd() { return null; }
            public Integer getChunkIndex() { return (int) chunkId; }
            public String getContent() { return content; }
            public Integer getWordCount() { return content.split(" ").length; }
            public Double getFtScore() { return ftScore; }
        };
    }
}
