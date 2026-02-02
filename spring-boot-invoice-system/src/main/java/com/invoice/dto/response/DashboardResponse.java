package com.invoice.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Dashboard Response DTO
 * Contains all dashboard statistics and chart data.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardResponse {

    // ===== Counter Statistics =====
    private long totalInvoices;
    private long generatedInvoices;
    private long uploadedInvoices;
    private long paidInvoices;
    private long unpaidInvoices;
    private long debitInvoices;
    private long creditInvoices;
    private long draftInvoices;

    // ===== Amount Statistics =====
    private BigDecimal totalAmount;
    private BigDecimal paidAmount;
    private BigDecimal unpaidAmount;
    private BigDecimal debitAmount;
    private BigDecimal creditAmount;

    // ===== Chart Data =====
    // Format: List of {label, value} for frontend charts

    private List<ChartData> invoicesByCostCenter;      // Invoices per cost center
    private List<ChartData> invoicesByExpenseType;     // Invoices per expense type
    private List<ChartData> invoicesByPaymentStatus;   // PAID vs UNPAID
    private List<ChartData> invoicesByTransactionType; // DEBIT vs CREDIT
    private List<ChartData> invoicesByType;            // GENERATED vs UPLOADED

    // ===== Time-Based Statistics =====
    private TimeBasedStats today;
    private TimeBasedStats last7Days;
    private TimeBasedStats last30Days;

    /**
     * Chart Data - for labels and values
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChartData {
        private String label;   // Category name (e.g., "Marketing", "PAID")
        private long count;     // Number of invoices
        private BigDecimal amount; // Total amount
    }

    /**
     * Time-Based Statistics
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TimeBasedStats {
        private long invoiceCount;
        private BigDecimal totalAmount;
        private long paidCount;
        private long unpaidCount;
        private BigDecimal paidAmount;
        private BigDecimal unpaidAmount;
    }
}
