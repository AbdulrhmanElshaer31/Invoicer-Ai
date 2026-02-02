package com.invoice.entity;

import com.invoice.enums.InvoiceType;
import com.invoice.enums.PaymentStatus;
import com.invoice.enums.TransactionType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Invoice Entity
 * Represents an invoice in the system.
 * Can be either GENERATED (created from form) or UPLOADED (file upload).
 * 
 * Relationships:
 * - ExpenseType (1) → (N) Invoice
 */
@Entity
@Table(name = "invoices")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Invoice extends BaseEntity {

    // Invoice name (for uploaded: from filename, for generated: from form)
    @Column(nullable = false)
    private String name;

    // Invoice number (optional, for generated invoices)
    @Column(name = "invoice_number")
    private String invoiceNumber;

    // Amount of the invoice
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    // Invoice date
    @Column(name = "invoice_date")
    private LocalDate invoiceDate;

    // Due date for payment
    @Column(name = "due_date")
    private LocalDate dueDate;

    // Description or notes
    @Column(length = 1000)
    private String description;

    // Type: GENERATED or UPLOADED
    @Enumerated(EnumType.STRING)
    @Column(name = "invoice_type", nullable = false)
    private InvoiceType invoiceType;

    // Payment status: PAID or UNPAID
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false)
    private PaymentStatus paymentStatus;

    // Transaction type: DEBIT or CREDIT
    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false)
    private TransactionType transactionType;

    // Is this a draft? (only for generated invoices)
    @Column(name = "is_draft")
    @Builder.Default
    private boolean isDraft = false;

    // File path for uploaded invoices or generated PDFs
    @Column(name = "file_path")
    private String filePath;

    // Original file name (for uploaded invoices)
    @Column(name = "original_file_name")
    private String originalFileName;

    // File type (pdf, jpg, png, etc.)
    @Column(name = "file_type")
    private String fileType;

    // The expense type this invoice belongs to
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "expense_type_id", nullable = false)
    private ExpenseType expenseType;

    // ===== Additional fields for generated invoices =====

    // Customer/Client name
    @Column(name = "customer_name")
    private String customerName;

    // Customer address
    @Column(name = "customer_address", length = 500)
    private String customerAddress;

    // Items details (stored as JSON string for simplicity)
    @Column(name = "items_json", length = 2000)
    private String itemsJson;

    // Tax amount
    @Column(precision = 15, scale = 2)
    private BigDecimal tax;

    // Discount amount
    @Column(precision = 15, scale = 2)
    private BigDecimal discount;

    // Total amount (after tax and discount)
    @Column(name = "total_amount", precision = 15, scale = 2)
    private BigDecimal totalAmount;
}
