package com.invoice.controller;

import com.invoice.dto.request.CostCenterRequest;
import com.invoice.dto.response.ApiResponse;
import com.invoice.dto.response.CostCenterResponse;
import com.invoice.entity.User;
import com.invoice.security.CurrentUser;
import com.invoice.service.CostCenterService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Cost Center Controller
 * Handles CRUD operations for cost centers.
 * All endpoints require authentication.
 */
@RestController
@RequestMapping("/api/cost-centers")
@RequiredArgsConstructor
public class CostCenterController {

    private final CostCenterService costCenterService;

    /**
     * Create a new cost center
     * POST /api/cost-centers
     */
    @PostMapping
    public ResponseEntity<ApiResponse<CostCenterResponse>> create(
            @CurrentUser User user,
            @Valid @RequestBody CostCenterRequest request
    ) {
        CostCenterResponse response = costCenterService.create(user, request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.created("Cost center created successfully", response));
    }

    /**
     * Get all cost centers for current user
     * GET /api/cost-centers
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<CostCenterResponse>>> getAll(
            @CurrentUser User user
    ) {
        List<CostCenterResponse> response = costCenterService.getAllByUser(user.getId());
        return ResponseEntity.ok(ApiResponse.success("Cost centers retrieved successfully", response));
    }

    /**
     * Get cost center by ID
     * GET /api/cost-centers/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CostCenterResponse>> getById(
            @CurrentUser User user,
            @PathVariable Long id
    ) {
        CostCenterResponse response = costCenterService.getById(user.getId(), id);
        return ResponseEntity.ok(ApiResponse.success("Cost center retrieved successfully", response));
    }

    /**
     * Update cost center
     * PUT /api/cost-centers/{id}
     */
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<CostCenterResponse>> update(
            @CurrentUser User user,
            @PathVariable Long id,
            @Valid @RequestBody CostCenterRequest request
    ) {
        CostCenterResponse response = costCenterService.update(user.getId(), id, request);
        return ResponseEntity.ok(ApiResponse.success("Cost center updated successfully", response));
    }

    /**
     * Delete cost center (soft delete)
     * DELETE /api/cost-centers/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Object>> delete(
            @CurrentUser User user,
            @PathVariable Long id
    ) {
        costCenterService.delete(user.getId(), id);
        return ResponseEntity.ok(ApiResponse.success("Cost center deleted successfully"));
    }
}
