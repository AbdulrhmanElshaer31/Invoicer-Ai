package com.invoice.dto.response;

import com.invoice.entity.CostCenter;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Cost Center Response DTO
 * Used to return cost center information.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CostCenterResponse {

    private Long id;
    private String name;
    private String description;
    private Long userId;
    private int expenseTypeCount;  // Number of expense types in this cost center
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Convert entity to DTO
    public static CostCenterResponse fromEntity(CostCenter costCenter) {
        return CostCenterResponse.builder()
                .id(costCenter.getId())
                .name(costCenter.getName())
                .description(costCenter.getDescription())
                .userId(costCenter.getUser().getId())
                .expenseTypeCount(
                    (int) costCenter.getExpenseTypes().stream()
                        .filter(et -> !et.isDeleted())
                        .count()
                )
                .createdAt(costCenter.getCreatedAt())
                .updatedAt(costCenter.getUpdatedAt())
                .build();
    }
}
