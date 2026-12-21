package com.campus.courseqa.knowledge;

import com.campus.courseqa.knowledge.LowSatisfactionDtos.LowSatisfactionReport;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * CR-5A instructor endpoint: {@code GET /api/instructor/low-satisfaction}.
 *
 * <p>Returns the "Low-Satisfaction Questions" (questions rated "Not helpful"), with statistics
 * and conversion status. INSTRUCTOR: own courses only; ADMIN: everything. Students receive 403.
 * The conversion itself uses the existing {@code POST /api/faqs} endpoint.</p>
 */
@RestController
@RequestMapping("/api/instructor/low-satisfaction")
public class LowSatisfactionController {

    private final LowSatisfactionService lowSatisfactionService;

    public LowSatisfactionController(LowSatisfactionService lowSatisfactionService) {
        this.lowSatisfactionService = lowSatisfactionService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public LowSatisfactionReport list(@RequestParam(required = false) Long courseId) {
        return lowSatisfactionService.list(courseId);
    }
}
