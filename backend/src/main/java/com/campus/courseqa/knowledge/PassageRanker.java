package com.campus.courseqa.knowledge;

import com.campus.courseqa.knowledge.HighlightService.MatchAnalysis;
import com.campus.courseqa.knowledge.SearchDtos.ScoreBreakdown;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Stage 2 of retrieval: explainable re-ranking of the full-text candidates.
 *
 * <p>Every candidate gets a score from 0 to 100 made of four transparent components:</p>
 * <pre>
 *   score = 100 x ( 0.45 x fullText   normalized MySQL MATCH relevance (best candidate = 1)
 *                 + 0.30 x coverage   share of query terms found as words in the passage
 *                 + 0.15 x phrase     share of adjacent query-term pairs appearing together
 *                 + 0.10 x section    share of query terms found in the section title )
 * </pre>
 * When MySQL's FULLTEXT index cannot be used (all terms shorter than 3 characters, LIKE
 * fallback), fullText is 0 and the remaining three weights are rescaled to sum to 100%.
 */
@Component
public class PassageRanker {

    public static final double WEIGHT_FULL_TEXT = 0.45;
    public static final double WEIGHT_COVERAGE = 0.30;
    public static final double WEIGHT_PHRASE = 0.15;
    public static final double WEIGHT_SECTION = 0.10;

    private final HighlightService highlightService;

    public PassageRanker(HighlightService highlightService) {
        this.highlightService = highlightService;
    }

    public record ScoredPassage(
            ChunkSearchRow row,
            double score,
            ScoreBreakdown breakdown,
            List<String> matchedTerms,
            List<HighlightRange> highlights
    ) {
    }

    public List<ScoredPassage> rank(List<ChunkSearchRow> candidates, QueryAnalysis analysis, int maxResults) {
        if (candidates == null || candidates.isEmpty()) {
            return List.of();
        }
        double maxFullText = 0.0;
        for (ChunkSearchRow row : candidates) {
            double value = row.getFtScore() == null ? 0.0 : row.getFtScore();
            if (value > maxFullText) {
                maxFullText = value;
            }
        }

        List<ScoredPassage> scored = new ArrayList<>();
        for (ChunkSearchRow row : candidates) {
            MatchAnalysis contentMatch = highlightService.analyzeMatch(row.getContent(), analysis.terms());
            // Guards the LIKE fallback: "ai" inside "maintain" is a substring, not a word match.
            if (contentMatch.matchedTerms().isEmpty()) {
                continue;
            }
            MatchAnalysis sectionMatch = highlightService.analyzeMatch(row.getSectionTitle(), analysis.terms());

            double coverage = (double) contentMatch.matchedTerms().size() / analysis.terms().size();
            double section = (double) sectionMatch.matchedTerms().size() / analysis.terms().size();
            double phrase = highlightService.phraseScore(row.getContent(), analysis.terms());
            double fullTextNorm = maxFullText > 0.0
                    ? Math.max(0.0, row.getFtScore() == null ? 0.0 : row.getFtScore()) / maxFullText
                    : 0.0;

            double score;
            if (maxFullText > 0.0) {
                score = 100.0 * (WEIGHT_FULL_TEXT * fullTextNorm + WEIGHT_COVERAGE * coverage
                        + WEIGHT_PHRASE * phrase + WEIGHT_SECTION * section);
            } else {
                double remaining = WEIGHT_COVERAGE + WEIGHT_PHRASE + WEIGHT_SECTION;
                score = 100.0 * (WEIGHT_COVERAGE * coverage + WEIGHT_PHRASE * phrase
                        + WEIGHT_SECTION * section) / remaining;
            }

            ScoreBreakdown breakdown = new ScoreBreakdown(
                    round(fullTextNorm, 4), round(coverage, 4), round(phrase, 4), round(section, 4));
            scored.add(new ScoredPassage(row, score, breakdown,
                    List.copyOf(contentMatch.matchedTerms()), contentMatch.ranges()));
        }

        scored.sort(Comparator.comparingDouble(ScoredPassage::score).reversed()
                .thenComparing(passage -> passage.breakdown().coverage(), Comparator.reverseOrder())
                .thenComparing(passage -> passage.breakdown().section(), Comparator.reverseOrder())
                .thenComparing(passage -> passage.breakdown().fullText(), Comparator.reverseOrder())
                .thenComparing(passage -> passage.row().getChunkIndex() == null ? 0 : passage.row().getChunkIndex())
                .thenComparing(passage -> passage.row().getDocumentId() == null ? 0L : passage.row().getDocumentId()));

        return scored.size() <= maxResults ? scored : List.copyOf(scored.subList(0, maxResults));
    }

    static double round(double value, int decimals) {
        double factor = Math.pow(10, decimals);
        return Math.round(value * factor) / factor;
    }
}
