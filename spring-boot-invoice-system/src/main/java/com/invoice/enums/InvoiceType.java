package com.invoice.enums;

/**
 * Invoice Type Enum
 * Defines whether an invoice was generated or uploaded.
 */
public enum InvoiceType {
    GENERATED,  // Invoice created from form input and generated as PDF
    UPLOADED    // Invoice uploaded as PDF/Image file
}
