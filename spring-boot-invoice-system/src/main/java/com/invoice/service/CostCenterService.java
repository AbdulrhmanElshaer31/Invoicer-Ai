package com.invoice.service;

import com.invoice.dto.request.CostCenterRequest;
import com.invoice.dto.response.CostCenterResponse;
import com.invoice.entity.CostCenter;
import com.invoice.entity.ExpenseType;
import com.invoice.entity.Invoice;
import com.invoice.entity.User;
import com.invoice.exception.BadRequestException;
import com.invoice.exception.ResourceNotFoundException;
import com.invoice.repository.CostCenterRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Cost Center Service
 * Handles CRUD operations for cost centers.
 */
@Service
@RequiredArgsConstructor
public class CostCenterService {

    private final CostCenterRepository costCenterRepository;

    /**
     * Create a new cost center
     */
    @Transactional
    public CostCenterResponse create(User user, CostCenterRequest request) {
        // Check if name already exists for this user
        if (costCenterRepository.existsByNameAndUserIdAndDeletedFalse(
                request.getName().trim(), user.getId())) {
            throw new BadRequestException("Cost center with this name already exists");
        }

        // Create cost center
        CostCenter costCenter = CostCenter.builder()
                .name(request.getName().trim())
                .description(request.getDescription())
                .user(user)
                .build();

        costCenter = costCenterRepository.save(costCenter);
        return CostCenterResponse.fromEntity(costCenter);
    }

    /**
     * Get all cost centers for a user
     */
    public List<CostCenterResponse> getAllByUser(Long userId) {
        return costCenterRepository.findByUserIdAndDeletedFalseOrderByCreatedAtDesc(userId)
                .stream()
                .map(CostCenterResponse::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get cost center by ID
     */
    public CostCenterResponse getById(Long userId, Long id) {
        CostCenter costCenter = findByIdAndUserId(id, userId);
        return CostCenterResponse.fromEntity(costCenter);
    }

    /**
     * Update cost center
     */
    @Transactional
    public CostCenterResponse update(Long userId, Long id, CostCenterRequest request) {
        CostCenter costCenter = findByIdAndUserId(id, userId);

        // Check if new name conflicts with existing (excluding current)
        if (!costCenter.getName().equals(request.getName().trim())) {
            if (costCenterRepository.existsByNameAndUserIdAndDeletedFalse(
                    request.getName().trim(), userId)) {
                throw new BadRequestException("Cost center with this name already exists");
            }
        }

        // Update fields
        costCenter.setName(request.getName().trim());
        costCenter.setDescription(request.getDescription());

        costCenter = costCenterRepository.save(costCenter);
        return CostCenterResponse.fromEntity(costCenter);
    }

    /**
     * Delete cost center (soft delete)
     * Also deletes all related expense types and invoices
     */
    @Transactional
    public void delete(Long userId, Long id) {
        CostCenter costCenter = findByIdAndUserId(id, userId);

        // Soft delete all related expense types and their invoices
        for (ExpenseType expenseType : costCenter.getExpenseTypes()) {
            if (!expenseType.isDeleted()) {
                // Soft delete all invoices for this expense type
                for (Invoice invoice : expenseType.getInvoices()) {
                    if (!invoice.isDeleted()) {
                        invoice.setDeleted(true);
                    }
                }
                expenseType.setDeleted(true);
            }
        }

        // Soft delete the cost center
        costCenter.setDeleted(true);
        costCenterRepository.save(costCenter);
    }

    /**
     * Helper method to find cost center by ID and user ID
     */
    private CostCenter findByIdAndUserId(Long id, Long userId) {
        return costCenterRepository.findByIdAndUserIdAndDeletedFalse(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cost center", "id", id));
    }
}
