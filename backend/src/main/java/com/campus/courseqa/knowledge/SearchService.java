package com.campus.courseqa.knowledge;

import com.campus.courseqa.common.exception.BadRequestException;
import com.campus.courseqa.course.Course;
import com.campus.courseqa.course.CourseRepository;
import com.campus.courseqa.document.CourseDocumentRepository;
import com.campus.courseqa.faq.Faq;
import com.campus.courseqa.faq.FaqMatcher;
import com.campus.courseqa.faq.FaqMatcher.FaqMatch;
import com.campus.courseqa.knowledge.PassageRanker.ScoredPassage;
import com.campus.courseqa.knowledge.SearchDtos.FaqMatchResult;
import com.campus.courseqa.knowledge.SearchDtos.PassageResult;
import com.campus.courseqa.knowledge.SearchDtos.SearchRequest;
import com.campus.courseqa.knowledge.SearchDtos.SearchResponse;
import com.campus.courseqa.security.CurrentUser;
import com.campus.courseqa.security.UserPrincipal;
import com.campus.courseqa.user.User;
import com.campus.courseqa.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Orchestrates one student query:
 * analyse query -> match FAQs -> retrieve & rank passages -> persist history + snapshots -> respond.
 * The whole method is one transaction, so a query is either fully recorded or not recorded at all.
 */
@Service
public class SearchService {

    private final QueryAnalyzer queryAnalyzer;
    private final FaqMatcher faqMatcher;
    private final PassageRetriever passageRetriever;
    private final QueryHistoryRepository historyRepository;
    private final QueryResultPassageRepository passageRepository;
    private final KnowledgeChunkRepository chunkRepository;
    private final CourseDocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final CurrentUser currentUser;

    public SearchService(QueryAnalyzer queryAnalyzer, FaqMatcher faqMatcher, PassageRetriever passageRetriever,
                         QueryHistoryRepository historyRepository, QueryResultPassageRepository passageRepository,
                         KnowledgeChunkRepository chunkRepository, CourseDocumentRepository documentRepository,
                         UserRepository userRepository, CourseRepository courseRepository, CurrentUser currentUser) {
        this.queryAnalyzer = queryAnalyzer;
        this.faqMatcher = faqMatcher;
        this.passageRetriever = passageRetriever;
        this.historyRepository = historyRepository;
        this.passageRepository = passageRepository;
        this.chunkRepository = chunkRepository;
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
        this.currentUser = currentUser;
    }

    @Transactional
    public SearchResponse search(SearchRequest request) {
        long startedNanos = System.nanoTime();
        UserPrincipal principal = currentUser.require();

        QueryAnalysis analysis = queryAnalyzer.analyze(request.query());

        Course courseFilter = null;
        if (request.courseId() != null) {
            courseFilter = courseRepository.findById(request.courseId())
                    .orElseThrow(() -> new BadRequestException("INVALID_COURSE_FILTER", "Selected course does not exist"));
        }

        List<FaqMatch> faqMatches = faqMatcher.match(analysis, request.courseId());
        List<ScoredPassage> ranked = passageRetriever.retrieve(analysis, request.courseId());

        int durationMs = (int) ((System.nanoTime() - startedNanos) / 1_000_000);
        User user = userRepository.getReferenceById(principal.getId());
        Faq topFaq = faqMatches.isEmpty() ? null : faqMatches.get(0).faq();

        QueryHistory history = new QueryHistory(
                user, analysis.rawQuery(), analysis.normalizedQuery(), courseFilter,
                courseFilter == null ? null : truncate(courseFilter.getCode() + " - " + courseFilter.getName(), 200),
                faqMatches.size(), topFaq,
                topFaq == null ? null : topFaq.getQuestion(),
                topFaq == null ? null : topFaq.getAnswer(),
                durationMs);
        history.setResultCount(ranked.size());
        history = historyRepository.save(history);

        List<QueryResultPassage> snapshots = new ArrayList<>();
        int rank = 1;
        for (ScoredPassage passage : ranked) {
            ChunkSearchRow row = passage.row();
            snapshots.add(new QueryResultPassage(
                    history,
                    chunkRepository.getReferenceById(row.getChunkId()),
                    documentRepository.getReferenceById(row.getDocumentId()),
                    rank++,
                    PassageRanker.round(passage.score(), 2),
                    String.join(",", passage.matchedTerms()),
                    row.getContent(),
                    truncate(row.getDocumentTitle(), 200),
                    truncate(row.getCourseCode(), 20),
                    truncate(row.getSectionTitle(), 255),
                    row.getPageStart(),
                    row.getPageEnd(),
                    row.getChunkIndex()));
        }
        passageRepository.saveAll(snapshots);

        List<FaqMatchResult> faqResults = faqMatches.stream().map(this::toFaqResult).toList();
        List<PassageResult> passageResults = new ArrayList<>();
        rank = 1;
        for (ScoredPassage passage : ranked) {
            ChunkSearchRow row = passage.row();
            passageResults.add(new PassageResult(
                    rank++,
                    row.getChunkId(),
                    row.getDocumentId(),
                    row.getDocumentTitle(),
                    row.getCourseId(),
                    row.getCourseCode(),
                    row.getCourseName(),
                    row.getSectionTitle(),
                    row.getPageStart(),
                    row.getPageEnd(),
                    row.getChunkIndex(),
                    row.getContent(),
                    passage.highlights(),
                    PassageRanker.round(passage.score(), 2),
                    passage.breakdown(),
                    passage.matchedTerms(),
                    true));
        }

        String answerMode;
        if (!faqResults.isEmpty() && !passageResults.isEmpty()) {
            answerMode = "FAQ_AND_PASSAGES";
        } else if (!faqResults.isEmpty()) {
            answerMode = "FAQ_ONLY";
        } else if (!passageResults.isEmpty()) {
            answerMode = "PASSAGES_ONLY";
        } else {
            answerMode = "NO_RESULTS";
        }

        return new SearchResponse(analysis.rawQuery(), analysis.normalizedQuery(), analysis.terms(),
                faqResults, passageResults, passageResults.size(), answerMode, history.getId(), durationMs);
    }

    private FaqMatchResult toFaqResult(FaqMatch match) {
        Faq faq = match.faq();
        return new FaqMatchResult(
                faq.getId(), faq.getQuestion(), faq.getAnswer(), PassageRanker.round(match.score(), 2),
                faq.getCourse() == null ? null : faq.getCourse().getId(),
                faq.getCourse() == null ? null : faq.getCourse().getName(),
                faq.getDocument() == null ? null : faq.getDocument().getId(),
                faq.getDocument() == null ? null : faq.getDocument().getTitle(),
                match.matchedTerms());
    }

    private static String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
