package com.campus.courseqa.faq;

import com.campus.courseqa.faq.FaqDtos.FaqRequest;
import com.campus.courseqa.faq.FaqDtos.FaqResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** /api/faqs — read endpoint for all signed-in users, management endpoints for INSTRUCTOR/ADMIN. */
@RestController
@RequestMapping("/api/faqs")
public class FaqController {

    private final FaqService faqService;

    public FaqController(FaqService faqService) {
        this.faqService = faqService;
    }

    @GetMapping
    public List<FaqResponse> listActive(@RequestParam(required = false) Long courseId,
                                        @RequestParam(required = false) Long documentId) {
        return faqService.listActive(courseId, documentId);
    }

    @GetMapping("/manage")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public List<FaqResponse> listForManagement(@RequestParam(required = false) Long courseId,
                                               @RequestParam(required = false) String q) {
        return faqService.listForManagement(courseId, q);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public FaqResponse create(@Valid @RequestBody FaqRequest request) {
        return faqService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public FaqResponse update(@PathVariable Long id, @Valid @RequestBody FaqRequest request) {
        return faqService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        faqService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
