package com.invoice.service;

import com.invoice.dto.response.DashboardResponse;
import com.invoice.dto.response.DashboardResponse.ChartData;
import com.invoice.dto.response.DashboardResponse.TimeBasedStats;
import com.invoice.entity.Invoice;
import com.invoice.enums.InvoiceType;
import com.invoice.enums.PaymentStatus;
import com.invoice.enums.TransactionType;
import com.invoice.repository.CostCenterRepository;
import com.invoice.repository.InvoiceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Dashboard Service
 * Provides statistics and chart data for the dashboard.
 */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final InvoiceRepository invoiceRepository;
    private final CostCenterRepository costCenterRepository;

    /**
     * Get complete dashboard data
     */
    public DashboardResponse getDashboard(Long userId) {
        // Get all invoices for user
        List<Invoice> allInvoices = invoiceRepository.findAllByUserId(userId);

        // Build dashboard response
        return DashboardResponse.builder()
                // Counter statistics
                .totalInvoices(allInvoices.size())
                .generatedInvoices(countByType(allInvoices, InvoiceType.GENERATED))
                .uploadedInvoices(countByType(allInvoices, InvoiceType.UPLOADED))
                .paidInvoices(countByPaymentStatus(allInvoices, PaymentStatus.PAID))
                .unpaidInvoices(countByPaymentStatus(allInvoices, PaymentStatus.UNPAID))
                .debitInvoices(countByTransactionType(allInvoices, TransactionType.DEBIT))
                .creditInvoices(countByTransactionType(allInvoices, TransactionType.CREDIT))
                .draftInvoices(countDrafts(allInvoices))

                // Amount statistics
                .totalAmount(sumAmount(allInvoices))
                .paidAmount(sumAmountByPaymentStatus(allInvoices, PaymentStatus.PAID))
                .unpaidAmount(sumAmountByPaymentStatus(allInvoices, PaymentStatus.UNPAID))
                .debitAmount(sumAmountByTransactionType(allInvoices, TransactionType.DEBIT))
                .creditAmount(sumAmountByTransactionType(allInvoices, TransactionType.CREDIT))

                // Chart data
                .invoicesByCostCenter(groupByCostCenter(allInvoices))
                .invoicesByExpenseType(groupByExpenseType(allInvoices))
                .invoicesByPaymentStatus(groupByPaymentStatus(allInvoices))
                .invoicesByTransactionType(groupByTransactionType(allInvoices))
                .invoicesByType(groupByInvoiceType(allInvoices))

                // Time-based statistics
                .today(getTimeBasedStats(allInvoices, LocalDate.now(), LocalDate.now()))
                .last7Days(getTimeBasedStats(allInvoices, LocalDate.now().minusDays(6), LocalDate.now()))
                .last30Days(getTimeBasedStats(allInvoices, LocalDate.now().minusDays(29), LocalDate.now()))
                .build();
    }

    // ===================== COUNT METHODS =====================

    private long countByType(List<Invoice> invoices, InvoiceType type) {
        return invoices.stream()
                .filter(i -> i.getInvoiceType() == type)
                .count();
    }

    private long countByPaymentStatus(List<Invoice> invoices, PaymentStatus status) {
        return invoices.stream()
                .filter(i -> i.getPaymentStatus() == status)
                .count();
    }

    private long countByTransactionType(List<Invoice> invoices, TransactionType type) {
        return invoices.stream()
                .filter(i -> i.getTransactionType() == type)
                .count();
    }

    private long countDrafts(List<Invoice> invoices) {
        return invoices.stream()
                .filter(Invoice::isDraft)
                .count();
    }

    // ===================== SUM METHODS =====================

    private BigDecimal sumAmount(List<Invoice> invoices) {
        return invoices.stream()
                .map(i -> i.getTotalAmount() != null ? i.getTotalAmount() : i.getAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal sumAmountByPaymentStatus(List<Invoice> invoices, PaymentStatus status) {
        return invoices.stream()
                .filter(i -> i.getPaymentStatus() == status)
                .map(i -> i.getTotalAmount() != null ? i.getTotalAmount() : i.getAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal sumAmountByTransactionType(List<Invoice> invoices, TransactionType type) {
        return invoices.stream()
                .filter(i -> i.getTransactionType() == type)
                .map(i -> i.getTotalAmount() != null ? i.getTotalAmount() : i.getAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // ===================== GROUP BY METHODS (For Charts) =====================

    private List<ChartData> groupByCostCenter(List<Invoice> invoices) {
        Map<String, ChartData> grouped = new HashMap<>();

        for (Invoice invoice : invoices) {
            String costCenterName = invoice.getExpenseType().getCostCenter().getName();
            BigDecimal amount = invoice.getTotalAmount() != null ? invoice.getTotalAmount() : invoice.getAmount();

            ChartData data = grouped.getOrDefault(costCenterName, 
                    ChartData.builder().label(costCenterName).count(0).amount(BigDecimal.ZERO).build());
            
            data.setCount(data.getCount() + 1);
            data.setAmount(data.getAmount().add(amount));
            grouped.put(costCenterName, data);
        }

        return new ArrayList<>(grouped.values());
    }

    private List<ChartData> groupByExpenseType(List<Invoice> invoices) {
        Map<String, ChartData> grouped = new HashMap<>();

        for (Invoice invoice : invoices) {
            String expenseTypeName = invoice.getExpenseType().getName();
            BigDecimal amount = invoice.getTotalAmount() != null ? invoice.getTotalAmount() : invoice.getAmount();

            ChartData data = grouped.getOrDefault(expenseTypeName,
                    ChartData.builder().label(expenseTypeName).count(0).amount(BigDecimal.ZERO).build());
            
            data.setCount(data.getCount() + 1);
            data.setAmount(data.getAmount().add(amount));
            grouped.put(expenseTypeName, data);
        }

        return new ArrayList<>(grouped.values());
    }

    private List<ChartData> groupByPaymentStatus(List<Invoice> invoices) {
        List<ChartData> result = new ArrayList<>();

        for (PaymentStatus status : PaymentStatus.values()) {
            long count = countByPaymentStatus(invoices, status);
            BigDecimal amount = sumAmountByPaymentStatus(invoices, status);
            
            result.add(ChartData.builder()
                    .label(status.toString())
                    .count(count)
                    .amount(amount)
                    .build());
        }

        return result;
    }

    private List<ChartData> groupByTransactionType(List<Invoice> invoices) {
        List<ChartData> result = new ArrayList<>();

        for (TransactionType type : TransactionType.values()) {
            long count = countByTransactionType(invoices, type);
            BigDecimal amount = sumAmountByTransactionType(invoices, type);
            
            result.add(ChartData.builder()
                    .label(type.toString())
                    .count(count)
                    .amount(amount)
                    .build());
        }

        return result;
    }

    private List<ChartData> groupByInvoiceType(List<Invoice> invoices) {
        List<ChartData> result = new ArrayList<>();

        for (InvoiceType type : InvoiceType.values()) {
            long count = countByType(invoices, type);
            BigDecimal amount = invoices.stream()
                    .filter(i -> i.getInvoiceType() == type)
                    .map(i -> i.getTotalAmount() != null ? i.getTotalAmount() : i.getAmount())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            
            result.add(ChartData.builder()
                    .label(type.toString())
                    .count(count)
                    .amount(amount)
                    .build());
        }

        return result;
    }

    // ===================== TIME-BASED STATS =====================

    private TimeBasedStats getTimeBasedStats(List<Invoice> invoices, LocalDate startDate, LocalDate endDate) {
        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.atTime(LocalTime.MAX);

        // Filter invoices by date range
        List<Invoice> filtered = invoices.stream()
                .filter(i -> i.getCreatedAt() != null)
                .filter(i -> !i.getCreatedAt().isBefore(startDateTime))
                .filter(i -> !i.getCreatedAt().isAfter(endDateTime))
                .toList();

        return TimeBasedStats.builder()
                .invoiceCount(filtered.size())
                .totalAmount(sumAmount(filtered))
                .paidCount(countByPaymentStatus(filtered, PaymentStatus.PAID))
                .unpaidCount(countByPaymentStatus(filtered, PaymentStatus.UNPAID))
                .paidAmount(sumAmountByPaymentStatus(filtered, PaymentStatus.PAID))
                .unpaidAmount(sumAmountByPaymentStatus(filtered, PaymentStatus.UNPAID))
                .build();
    }
}
