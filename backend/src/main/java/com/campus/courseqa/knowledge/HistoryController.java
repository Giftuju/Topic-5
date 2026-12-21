package com.campus.courseqa.knowledge;

import com.campus.courseqa.common.PageResponse;
import com.campus.courseqa.knowledge.FeedbackDtos.FeedbackRequest;
import com.campus.courseqa.knowledge.FeedbackDtos.FeedbackResponse;
import com.campus.courseqa.knowledge.HistoryDtos.HistoryDetail;
import com.campus.courseqa.knowledge.HistoryDtos.HistorySummary;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** /api/history — always scoped to the signed-in user's own queries. */
@RestController
@RequestMapping("/api/history")
public class HistoryController {

    private final HistoryService historyService;

    public HistoryController(HistoryService historyService) {
        this.historyService = historyService;
    }

    @GetMapping
    public PageResponse<HistorySummary> listMine(@RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "10") int size,
                                                 @RequestParam(required = false) Long courseId) {
        return historyService.listMine(page, size, courseId);
    }

    @GetMapping("/{id}")
    public HistoryDetail getMine(@PathVariable Long id) {
        return historyService.getMine(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMine(@PathVariable Long id) {
        historyService.deleteMine(id);
        return ResponseEntity.noContent().build();
    }

    /** CR-5A: submit or change the student's own feedback (helpful / not helpful + optional comment). */
    @PutMapping("/{id}/feedback")
    public FeedbackResponse submitFeedback(@PathVariable Long id, @Valid @RequestBody FeedbackRequest request) {
        return historyService.submitFeedback(id, request);
    }
}
