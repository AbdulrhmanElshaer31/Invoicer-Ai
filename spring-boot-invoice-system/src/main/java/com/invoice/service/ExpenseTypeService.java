package com.invoice.service;

import com.invoice.dto.request.ExpenseTypeRequest;
import com.invoice.dto.response.ExpenseTypeResponse;
import com.invoice.entity.CostCenter;
import com.invoice.entity.ExpenseType;
import com.invoice.entity.Invoice;
import com.invoice.exception.BadRequestException;
import com.invoice.exception.ResourceNotFoundException;
import com.invoice.exception.UnauthorizedException;
import com.invoice.repository.CostCenterRepository;
import com.invoice.repository.ExpenseTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Expense Type Service
 * Handles CRUD operations for expense types.
 */
@Service
@RequiredArgsConstructor
public class ExpenseTypeService {

    private final ExpenseTypeRepository expenseTypeRepository;
    private final CostCenterRepository costCenterRepository;

    /**
     * Create a new expense type
     */
    @Transactional
    public ExpenseTypeResponse create(Long userId, ExpenseTypeRequest request) {
        // Find and validate cost center belongs to user
        CostCenter costCenter = costCenterRepository
                .findByIdAndUserIdAndDeletedFalse(request.getCostCenterId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cost center", "id", request.getCostCenterId()));

        // Check if name already exists for this cost center
        if (expenseTypeRepository.existsByNameAndCostCenterIdAndDeletedFalse(
                request.getName().trim(), request.getCostCenterId())) {
            throw new BadRequestException("Expense type with this name already exists in this cost center");
        }

        // Create expense type
        ExpenseType expenseType = ExpenseType.builder()
                .name(request.getName().trim())
                .description(request.getDescription())
                .costCenter(costCenter)
                .build();

        expenseType = expenseTypeRepository.save(expenseType);
        return ExpenseTypeResponse.fromEntity(expenseType);
    }

    /**
     * Get all expense types for a user
     */
    public List<ExpenseTypeResponse> getAllByUser(Long userId) {
        return expenseTypeRepository.findAllByUserId(userId)
                .stream()
                .map(ExpenseTypeResponse::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get all expense types for a cost center
     */
    public List<ExpenseTypeResponse> getAllByCostCenter(Long userId, Long costCenterId) {
        // Validate cost center belongs to user
        costCenterRepository.findByIdAndUserIdAndDeletedFalse(costCenterId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cost center", "id", costCenterId));

        return expenseTypeRepository.findByCostCenterIdAndDeletedFalseOrderByCreatedAtDesc(costCenterId)
                .stream()
                .map(ExpenseTypeResponse::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get expense type by ID
     */
    public ExpenseTypeResponse getById(Long userId, Long id) {
        ExpenseType expenseType = findByIdAndValidateUser(id, userId);
        return ExpenseTypeResponse.fromEntity(expenseType);
    }

    /**
     * Update expense type
     */
    @Transactional
    public ExpenseTypeResponse update(Long userId, Long id, ExpenseTypeRequest request) {
        ExpenseType expenseType = findByIdAndValidateUser(id, userId);

        // If changing cost center
        if (!expenseType.getCostCenter().getId().equals(request.getCostCenterId())) {
            CostCenter newCostCenter = costCenterRepository
                    .findByIdAndUserIdAndDeletedFalse(request.getCostCenterId(), userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Cost center", "id", request.getCostCenterId()));
            expenseType.setCostCenter(newCostCenter);
        }

        // Check if new name conflicts
        if (!expenseType.getName().equals(request.getName().trim())) {
            if (expenseTypeRepository.existsByNameAndCostCenterIdAndDeletedFalse(
                    request.getName().trim(), request.getCostCenterId())) {
                throw new BadRequestException("Expense type with this name already exists in this cost center");
            }
        }

        // Update fields
        expenseType.setName(request.getName().trim());
        expenseType.setDescription(request.getDescription());

        expenseType = expenseTypeRepository.save(expenseType);
        return ExpenseTypeResponse.fromEntity(expenseType);
    }

    /**
     * Delete expense type (soft delete)
     * Also deletes all related invoices
     */
    @Transactional
    public void delete(Long userId, Long id) {
        ExpenseType expenseType = findByIdAndValidateUser(id, userId);

        // Soft delete all related invoices
        for (Invoice invoice : expenseType.getInvoices()) {
            if (!invoice.isDeleted()) {
                invoice.setDeleted(true);
            }
        }

        // Soft delete the expense type
        expenseType.setDeleted(true);
        expenseTypeRepository.save(expenseType);
    }

    /**
     * Helper method to find expense type and validate it belongs to user
     */
    private ExpenseType findByIdAndValidateUser(Long id, Long userId) {
        ExpenseType expenseType = expenseTypeRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Expense type", "id", id));

        // Check if expense type belongs to user (through cost center)
        if (!expenseType.getCostCenter().getUser().getId().equals(userId)) {
            throw new UnauthorizedException("You don't have access to this expense type");
        }

        return expenseType;
    }
}
