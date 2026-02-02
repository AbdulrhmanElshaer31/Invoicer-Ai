package com.invoice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Cost Center Request DTO
 * Used for creating and updating cost centers.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CostCenterRequest {

    @NotBlank(message = "Cost center name is required")
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    private String name;

    @Size(max = 500, message = "Description cannot exceed 500 characters")
    private String description;
}
