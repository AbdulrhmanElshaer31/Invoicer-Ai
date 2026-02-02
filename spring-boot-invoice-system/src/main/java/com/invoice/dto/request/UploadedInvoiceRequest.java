package com.invoice.dto.request;

import com.invoice.enums.PaymentStatus;
import com.invoice.enums.TransactionType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Uploaded Invoice Request DTO
 * Used for uploading invoices as PDF/Image files.
 * Note: The invoice name is derived from the uploaded file name (handled by frontend).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UploadedInvoiceRequest {

    // Invoice name (from file name, provided by frontend)
    private String name;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
    private BigDecimal amount;

    @NotNull(message = "Expense type ID is required")
    private Long expenseTypeId;

    @NotNull(message = "Payment status is required")
    private PaymentStatus paymentStatus;

    @NotNull(message = "Transaction type is required")
    private TransactionType transactionType;

    private String description;
}
