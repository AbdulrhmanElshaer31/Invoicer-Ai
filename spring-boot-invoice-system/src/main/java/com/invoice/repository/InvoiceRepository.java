package com.invoice.repository;

import com.invoice.entity.Invoice;
import com.invoice.enums.InvoiceType;
import com.invoice.enums.PaymentStatus;
import com.invoice.enums.TransactionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Invoice Repository
 * Handles database operations for Invoice entity.
 */
@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    // Find by ID (excluding deleted)
    Optional<Invoice> findByIdAndDeletedFalse(Long id);

    // Find all invoices for an expense type (excluding deleted)
    List<Invoice> findByExpenseTypeIdAndDeletedFalseOrderByCreatedAtDesc(Long expenseTypeId);

    // Find all invoices for a user (through expense type -> cost center)
    @Query("SELECT i FROM Invoice i " +
           "WHERE i.expenseType.costCenter.user.id = :userId " +
           "AND i.deleted = false " +
           "AND i.expenseType.deleted = false " +
           "AND i.expenseType.costCenter.deleted = false " +
           "ORDER BY i.createdAt DESC")
    List<Invoice> findAllByUserId(@Param("userId") Long userId);

    // Find invoices by type for a user
    @Query("SELECT i FROM Invoice i " +
           "WHERE i.expenseType.costCenter.user.id = :userId " +
           "AND i.invoiceType = :invoiceType " +
           "AND i.deleted = false " +
           "AND i.expenseType.deleted = false " +
           "AND i.expenseType.costCenter.deleted = false " +
           "ORDER BY i.createdAt DESC")
    List<Invoice> findByUserIdAndInvoiceType(
        @Param("userId") Long userId, 
        @Param("invoiceType") InvoiceType invoiceType
    );

    // ===== Dashboard Statistics Queries =====

    // Count by invoice type for a user
    @Query("SELECT COUNT(i) FROM Invoice i " +
           "WHERE i.expenseType.costCenter.user.id = :userId " +
           "AND i.invoiceType = :invoiceType " +
           "AND i.deleted = false " +
           "AND i.expenseType.deleted = false " +
           "AND i.expenseType.costCenter.deleted = false")
    long countByUserIdAndInvoiceType(
        @Param("userId") Long userId, 
        @Param("invoiceType") InvoiceType invoiceType
    );

    // Count by payment status for a user
    @Query("SELECT COUNT(i) FROM Invoice i " +
           "WHERE i.expenseType.costCenter.user.id = :userId " +
           "AND i.paymentStatus = :paymentStatus " +
           "AND i.deleted = false " +
           "AND i.expenseType.deleted = false " +
           "AND i.expenseType.costCenter.deleted = false")
    long countByUserIdAndPaymentStatus(
        @Param("userId") Long userId, 
        @Param("paymentStatus") PaymentStatus paymentStatus
    );

    // Count by transaction type for a user
    @Query("SELECT COUNT(i) FROM Invoice i " +
           "WHERE i.expenseType.costCenter.user.id = :userId " +
           "AND i.transactionType = :transactionType " +
           "AND i.deleted = false " +
           "AND i.expenseType.deleted = false " +
           "AND i.expenseType.costCenter.deleted = false")
    long countByUserIdAndTransactionType(
        @Param("userId") Long userId, 
        @Param("transactionType") TransactionType transactionType
    );

    // Count draft invoices for a user
    @Query("SELECT COUNT(i) FROM Invoice i " +
           "WHERE i.expenseType.costCenter.user.id = :userId " +
           "AND i.isDraft = true " +
           "AND i.deleted = false " +
           "AND i.expenseType.deleted = false " +
           "AND i.expenseType.costCenter.deleted = false")
    long countDraftsByUserId(@Param("userId") Long userId);

    // Total invoices for a user
    @Query("SELECT COUNT(i) FROM Invoice i " +
           "WHERE i.expenseType.costCenter.user.id = :userId " +
           "AND i.deleted = false " +
           "AND i.expenseType.deleted = false " +
           "AND i.expenseType.costCenter.deleted = false")
    long countByUserId(@Param("userId") Long userId);

    // Find invoices created within a date range for a user
    @Query("SELECT i FROM Invoice i " +
           "WHERE i.expenseType.costCenter.user.id = :userId " +
           "AND i.createdAt >= :startDate " +
           "AND i.createdAt <= :endDate " +
           "AND i.deleted = false " +
           "AND i.expenseType.deleted = false " +
           "AND i.expenseType.costCenter.deleted = false")
    List<Invoice> findByUserIdAndDateRange(
        @Param("userId") Long userId,
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate
    );

    // Find invoices by cost center for a user
    @Query("SELECT i FROM Invoice i " +
           "WHERE i.expenseType.costCenter.id = :costCenterId " +
           "AND i.expenseType.costCenter.user.id = :userId " +
           "AND i.deleted = false " +
           "AND i.expenseType.deleted = false " +
           "AND i.expenseType.costCenter.deleted = false")
    List<Invoice> findByUserIdAndCostCenterId(
        @Param("userId") Long userId,
        @Param("costCenterId") Long costCenterId
    );
}
