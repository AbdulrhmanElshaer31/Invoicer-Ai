package com.invoice.controller;

import com.invoice.dto.response.ApiResponse;
import com.invoice.dto.response.DashboardResponse;
import com.invoice.entity.User;
import com.invoice.security.CurrentUser;
import com.invoice.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Dashboard Controller
 * Provides statistics and chart data for the dashboard.
 * All endpoints require authentication.
 */
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    /**
     * Get dashboard statistics and chart data
     * GET /api/dashboard
     */
    @GetMapping
    public ResponseEntity<ApiResponse<DashboardResponse>> getDashboard(
            @CurrentUser User user
    ) {
        DashboardResponse response = dashboardService.getDashboard(user.getId());
        return ResponseEntity.ok(ApiResponse.success("Dashboard data retrieved successfully", response));
    }
}
