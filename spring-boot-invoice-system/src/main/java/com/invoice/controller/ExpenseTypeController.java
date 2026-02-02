package com.invoice.controller;

import com.invoice.dto.request.ExpenseTypeRequest;
import com.invoice.dto.response.ApiResponse;
import com.invoice.dto.response.ExpenseTypeResponse;
import com.invoice.entity.User;
import com.invoice.security.CurrentUser;
import com.invoice.service.ExpenseTypeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Expense Type Controller
 * Handles CRUD operations for expense types.
 * All endpoints require authentication.
 */
@RestController
@RequestMapping("/api/expense-types")
@RequiredArgsConstructor
public class ExpenseTypeController {

    private final ExpenseTypeService expenseTypeService;

    /**
     * Create a new expense type
     * POST /api/expense-types
     */
    @PostMapping
    public ResponseEntity<ApiResponse<ExpenseTypeResponse>> create(
            @CurrentUser User user,
            @Valid @RequestBody ExpenseTypeRequest request
    ) {
        ExpenseTypeResponse response = expenseTypeService.create(user.getId(), request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.created("Expense type created successfully", response));
    }

    /**
     * Get all expense types for current user
     * GET /api/expense-types
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<ExpenseTypeResponse>>> getAll(
            @CurrentUser User user
    ) {
        List<ExpenseTypeResponse> response = expenseTypeService.getAllByUser(user.getId());
        return ResponseEntity.ok(ApiResponse.success("Expense types retrieved successfully", response));
    }

    /**
     * Get expense types by cost center
     * GET /api/expense-types/cost-center/{costCenterId}
     */
    @GetMapping("/cost-center/{costCenterId}")
    public ResponseEntity<ApiResponse<List<ExpenseTypeResponse>>> getByCostCenter(
            @CurrentUser User user,
            @PathVariable Long costCenterId
    ) {
        List<ExpenseTypeResponse> response = expenseTypeService.getAllByCostCenter(user.getId(), costCenterId);
        return ResponseEntity.ok(ApiResponse.success("Expense types retrieved successfully", response));
    }

    /**
     * Get expense type by ID
     * GET /api/expense-types/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ExpenseTypeResponse>> getById(
            @CurrentUser User user,
            @PathVariable Long id
    ) {
        ExpenseTypeResponse response = expenseTypeService.getById(user.getId(), id);
        return ResponseEntity.ok(ApiResponse.success("Expense type retrieved successfully", response));
    }

    /**
     * Update expense type
     * PUT /api/expense-types/{id}
     */
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ExpenseTypeResponse>> update(
            @CurrentUser User user,
            @PathVariable Long id,
            @Valid @RequestBody ExpenseTypeRequest request
    ) {
        ExpenseTypeResponse response = expenseTypeService.update(user.getId(), id, request);
        return ResponseEntity.ok(ApiResponse.success("Expense type updated successfully", response));
    }

    /**
     * Delete expense type (soft delete)
     * DELETE /api/expense-types/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Object>> delete(
            @CurrentUser User user,
            @PathVariable Long id
    ) {
        expenseTypeService.delete(user.getId(), id);
        return ResponseEntity.ok(ApiResponse.success("Expense type deleted successfully"));
    }
}
