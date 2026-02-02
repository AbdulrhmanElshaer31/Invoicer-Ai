package com.invoice.repository;

import com.invoice.entity.ExpenseType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Expense Type Repository
 * Handles database operations for ExpenseType entity.
 */
@Repository
public interface ExpenseTypeRepository extends JpaRepository<ExpenseType, Long> {

    // Find all expense types for a cost center (excluding deleted)
    List<ExpenseType> findByCostCenterIdAndDeletedFalseOrderByCreatedAtDesc(Long costCenterId);

    // Find by ID and cost center (excluding deleted)
    Optional<ExpenseType> findByIdAndCostCenterIdAndDeletedFalse(Long id, Long costCenterId);

    // Find by ID (excluding deleted)
    Optional<ExpenseType> findByIdAndDeletedFalse(Long id);

    // Find all expense types for a user (through cost center)
    @Query("SELECT et FROM ExpenseType et " +
           "WHERE et.costCenter.user.id = :userId " +
           "AND et.deleted = false " +
           "AND et.costCenter.deleted = false " +
           "ORDER BY et.createdAt DESC")
    List<ExpenseType> findAllByUserId(@Param("userId") Long userId);

    // Check if name exists for cost center (excluding deleted)
    boolean existsByNameAndCostCenterIdAndDeletedFalse(String name, Long costCenterId);

    // Count by cost center
    long countByCostCenterIdAndDeletedFalse(Long costCenterId);
}
