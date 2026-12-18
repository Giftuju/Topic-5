package com.campus.courseqa.admin;

import com.campus.courseqa.admin.AdminDtos.AdminStatsResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** /api/admin/stats — ADMIN only dashboard statistics. */
@RestController
@RequestMapping("/api/admin/stats")
public class AdminStatsController {

    private final AdminStatsService statsService;

    public AdminStatsController(AdminStatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public AdminStatsResponse stats() {
        return statsService.getStats();
    }
}
