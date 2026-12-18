package com.campus.courseqa.knowledge;

import com.campus.courseqa.common.PageResponse;
import com.campus.courseqa.common.exception.ForbiddenException;
import com.campus.courseqa.common.exception.NotFoundException;
import com.campus.courseqa.knowledge.HistoryDtos.HistoryDetail;
import com.campus.courseqa.knowledge.HistoryDtos.HistoryPassage;
import com.campus.courseqa.knowledge.HistoryDtos.HistorySummary;
import com.campus.courseqa.knowledge.HistoryDtos.TopFaqSnapshot;
import com.campus.courseqa.security.CurrentUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

/**
 * Personal query history. Every method is limited to the signed-in user's own records:
 * reading or deleting somebody else's history entry is rejected with 403.
 * Stored snapshots keep history readable after documents are edited or deleted;
 * sourceAvailable=false marks passages whose original document no longer exists.
 */
@Service
public class HistoryService {

    private final QueryHistoryRepository historyRepository;
    private final QueryResultPassageRepository passageRepository;
    private final HighlightService highlightService;
    private final CurrentUser currentUser;

    public HistoryService(QueryHistoryRepository historyRepository, QueryResultPassageRepository passageRepository,
                          HighlightService highlightService, CurrentUser currentUser) {
        this.historyRepository = historyRepository;
        this.passageRepository = passageRepository;
        this.highlightService = highlightService;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public PageResponse<HistorySummary> listMine(int page, int size) {
        Long userId = currentUser.id();
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);
        Page<QueryHistory> result = historyRepository.findByUserIdOrderByCreatedAtDesc(
                userId, PageRequest.of(safePage, safeSize));
        return PageResponse.from(result, history -> new HistorySummary(
                history.getId(), history.getQueryText(), history.getCourseNameSnapshot(),
                history.getResultCount(), history.getFaqMatchCount(), history.getTopFaqQuestion(),
                history.getDurationMs(), history.getCreatedAt()));
    }

    @Transactional(readOnly = true)
    public HistoryDetail getMine(Long id) {
        QueryHistory history = findOwned(id);
        List<QueryResultPassage> passages = passageRepository.findByQueryHistoryIdOrderByRankPositionAsc(history.getId());

        TopFaqSnapshot topFaq = null;
        if (history.getTopFaqQuestion() != null) {
            topFaq = new TopFaqSnapshot(
                    history.getTopFaq() == null ? null : history.getTopFaq().getId(),
                    history.getTopFaqQuestion(),
                    history.getTopFaqAnswer(),
                    history.getTopFaq() != null);
        }

        List<HistoryPassage> passageDtos = passages.stream().map(passage -> {
            List<String> matchedTerms = passage.getMatchedTerms() == null || passage.getMatchedTerms().isBlank()
                    ? List.of()
                    : Arrays.stream(passage.getMatchedTerms().split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
            List<HighlightRange> highlights = highlightService.analyzeMatch(passage.getPassageText(), matchedTerms).ranges();
            return new HistoryPassage(
                    passage.getRankPosition(),
                    passage.getChunk() == null ? null : passage.getChunk().getId(),
                    passage.getDocument() == null ? null : passage.getDocument().getId(),
                    passage.getDocumentTitleSnapshot(),
                    passage.getCourseCodeSnapshot(),
                    passage.getSectionTitleSnapshot(),
                    passage.getPageStartSnapshot(),
                    passage.getPageEndSnapshot(),
                    passage.getChunkIndexSnapshot(),
                    passage.getPassageText(),
                    highlights,
                    matchedTerms,
                    passage.getScore(),
                    passage.getDocument() != null);
        }).toList();

        return new HistoryDetail(
                history.getId(), history.getQueryText(), history.getNormalizedQuery(),
                history.getCourse() == null ? null : history.getCourse().getId(),
                history.getCourseNameSnapshot(), history.getResultCount(), history.getFaqMatchCount(),
                topFaq, history.getDurationMs(), history.getCreatedAt(), passageDtos);
    }

    @Transactional
    public void deleteMine(Long id) {
        QueryHistory history = findOwned(id);
        // Passages are removed by the database (ON DELETE CASCADE).
        historyRepository.delete(history);
    }

    private QueryHistory findOwned(Long id) {
        Long userId = currentUser.id();
        QueryHistory history = historyRepository.findWithDetailsById(id)
                .orElseThrow(() -> new NotFoundException("Query history entry not found"));
        if (!history.getUser().getId().equals(userId)) {
            throw new ForbiddenException("You can only view your own query history");
        }
        return history;
    }
}
