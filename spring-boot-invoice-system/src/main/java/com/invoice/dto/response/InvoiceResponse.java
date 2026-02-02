package com.invoice.dto.response;

import com.invoice.entity.Invoice;
import com.invoice.enums.InvoiceType;
import com.invoice.enums.PaymentStatus;
import com.invoice.enums.TransactionType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Invoice Response DTO
 * Used to return invoice information.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InvoiceResponse {

    private Long id;
    private String name;
    private String invoiceNumber;
    private BigDecimal amount;
    private LocalDate invoiceDate;
    private LocalDate dueDate;
    private String description;
    private InvoiceType invoiceType;
    private PaymentStatus paymentStatus;
    private TransactionType transactionType;
    private boolean isDraft;
    private String filePath;
    private String originalFileName;
    private String fileType;

    // Related entity info
    private Long expenseTypeId;
    private String expenseTypeName;
    private Long costCenterId;
    private String costCenterName;

    // For generated invoices
    private String customerName;
    private String customerAddress;
    private String itemsJson;
    private BigDecimal tax;
    private BigDecimal discount;
    private BigDecimal totalAmount;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Convert entity to DTO
    public static InvoiceResponse fromEntity(Invoice invoice) {
        return InvoiceResponse.builder()
                .id(invoice.getId())
                .name(invoice.getName())
                .invoiceNumber(invoice.getInvoiceNumber())
                .amount(invoice.getAmount())
                .invoiceDate(invoice.getInvoiceDate())
                .dueDate(invoice.getDueDate())
                .description(invoice.getDescription())
                .invoiceType(invoice.getInvoiceType())
                .paymentStatus(invoice.getPaymentStatus())
                .transactionType(invoice.getTransactionType())
                .isDraft(invoice.isDraft())
                .filePath(invoice.getFilePath())
                .originalFileName(invoice.getOriginalFileName())
                .fileType(invoice.getFileType())
                .expenseTypeId(invoice.getExpenseType().getId())
                .expenseTypeName(invoice.getExpenseType().getName())
                .costCenterId(invoice.getExpenseType().getCostCenter().getId())
                .costCenterName(invoice.getExpenseType().getCostCenter().getName())
                .customerName(invoice.getCustomerName())
                .customerAddress(invoice.getCustomerAddress())
                .itemsJson(invoice.getItemsJson())
                .tax(invoice.getTax())
                .discount(invoice.getDiscount())
                .totalAmount(invoice.getTotalAmount())
                .createdAt(invoice.getCreatedAt())
                .updatedAt(invoice.getUpdatedAt())
                .build();
    }
}
