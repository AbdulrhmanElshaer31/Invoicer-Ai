package com.invoice.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Cost Center Entity
 * Represents a cost center (department/category) for organizing expenses.
 * 
 * Relationships:
 * - User (1) → (N) CostCenter
 * - CostCenter (1) → (N) ExpenseType
 * 
 * Deletion Rule:
 * When a CostCenter is deleted, all its ExpenseTypes and their Invoices are also deleted.
 */
@Entity
@Table(name = "cost_centers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CostCenter extends BaseEntity {

    @Column(nullable = false)
    private String name;

    @Column(length = 500)
    private String description;

    // The user who owns this cost center
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // One cost center can have many expense types
    @OneToMany(mappedBy = "costCenter", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<ExpenseType> expenseTypes = new ArrayList<>();
}
