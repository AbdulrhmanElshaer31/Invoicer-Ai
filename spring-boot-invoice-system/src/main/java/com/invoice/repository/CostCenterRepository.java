package com.invoice.repository;

import com.invoice.entity.CostCenter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Cost Center Repository
 * Handles database operations for CostCenter entity.
 */
@Repository
public interface CostCenterRepository extends JpaRepository<CostCenter, Long> {

    // Find all cost centers for a user (excluding deleted)
    List<CostCenter> findByUserIdAndDeletedFalseOrderByCreatedAtDesc(Long userId);

    // Find by ID and user (excluding deleted)
    Optional<CostCenter> findByIdAndUserIdAndDeletedFalse(Long id, Long userId);

    // Find by ID (excluding deleted)
    Optional<CostCenter> findByIdAndDeletedFalse(Long id);

    // Check if name exists for user (excluding deleted)
    boolean existsByNameAndUserIdAndDeletedFalse(String name, Long userId);

    // Count by user
    long countByUserIdAndDeletedFalse(Long userId);
}
