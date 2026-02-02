package com.invoice.dto.response;

import com.invoice.entity.ExpenseType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Expense Type Response DTO
 * Used to return expense type information.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseTypeResponse {

    private Long id;
    private String name;
    private String description;
    private Long costCenterId;
    private String costCenterName;
    private int invoiceCount;  // Number of invoices for this expense type
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Convert entity to DTO
    public static ExpenseTypeResponse fromEntity(ExpenseType expenseType) {
        return ExpenseTypeResponse.builder()
                .id(expenseType.getId())
                .name(expenseType.getName())
                .description(expenseType.getDescription())
                .costCenterId(expenseType.getCostCenter().getId())
                .costCenterName(expenseType.getCostCenter().getName())
                .invoiceCount(
                    (int) expenseType.getInvoices().stream()
                        .filter(inv -> !inv.isDeleted())
                        .count()
                )
                .createdAt(expenseType.getCreatedAt())
                .updatedAt(expenseType.getUpdatedAt())
                .build();
    }
}
