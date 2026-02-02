package com.invoice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Expense Type Request DTO
 * Used for creating and updating expense types.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseTypeRequest {

    @NotBlank(message = "Expense type name is required")
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    private String name;

    @Size(max = 500, message = "Description cannot exceed 500 characters")
    private String description;

    @NotNull(message = "Cost center ID is required")
    private Long costCenterId;
}
