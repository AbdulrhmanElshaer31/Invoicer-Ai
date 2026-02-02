package com.invoice.dto.request;

import com.invoice.enums.PaymentStatus;
import com.invoice.enums.TransactionType;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Generated Invoice Request DTO
 * Used for creating invoices from form input.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GeneratedInvoiceRequest {

    @NotBlank(message = "Invoice name is required")
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    private String name;

    private String invoiceNumber;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
    private BigDecimal amount;

    private LocalDate invoiceDate;

    private LocalDate dueDate;

    @Size(max = 1000, message = "Description cannot exceed 1000 characters")
    private String description;

    @NotNull(message = "Payment status is required")
    private PaymentStatus paymentStatus;

    @NotNull(message = "Transaction type is required")
    private TransactionType transactionType;

    @NotNull(message = "Expense type ID is required")
    private Long expenseTypeId;

    // Is this a draft invoice?
    private boolean isDraft;

    // ===== Additional fields for PDF generation =====

    @Size(max = 100, message = "Customer name cannot exceed 100 characters")
    private String customerName;

    @Size(max = 500, message = "Customer address cannot exceed 500 characters")
    private String customerAddress;

    // JSON string containing invoice items
    private String itemsJson;

    @DecimalMin(value = "0", message = "Tax cannot be negative")
    private BigDecimal tax;

    @DecimalMin(value = "0", message = "Discount cannot be negative")
    private BigDecimal discount;
}
