package com.campus.courseqa.knowledge;

import com.campus.courseqa.config.AppProperties;
import com.campus.courseqa.knowledge.PassageRanker.ScoredPassage;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Stage 1 of retrieval: fetch candidate chunks from MySQL (FULLTEXT, or LIKE fallback for
 * very short terms) and hand them to the {@link PassageRanker}.
 */
@Component
public class PassageRetriever {

    private final KnowledgeChunkRepository chunkRepository;
    private final PassageRanker passageRanker;
    private final AppProperties properties;

    public PassageRetriever(KnowledgeChunkRepository chunkRepository, PassageRanker passageRanker,
                            AppProperties properties) {
        this.chunkRepository = chunkRepository;
        this.passageRanker = passageRanker;
        this.properties = properties;
    }

    public List<ScoredPassage> retrieve(QueryAnalysis analysis, Long courseId) {
        int candidateLimit = properties.getSearch().getMaxCandidates();
        List<ChunkSearchRow> candidates;
        if (analysis.hasFullTextTerms()) {
            String booleanQuery = analysis.booleanQuery();
            candidates = courseId == null
                    ? chunkRepository.findFullTextCandidates(booleanQuery, candidateLimit)
                    : chunkRepository.findFullTextCandidatesByCourse(booleanQuery, courseId, candidateLimit);
        } else {
            String term = analysis.likeTerm();
            candidates = courseId == null
                    ? chunkRepository.findLikeCandidates(term, candidateLimit)
                    : chunkRepository.findLikeCandidatesByCourse(term, courseId, candidateLimit);
        }
        return passageRanker.rank(candidates, analysis, properties.getSearch().getMaxResults());
    }
}
