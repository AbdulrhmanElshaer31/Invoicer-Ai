package com.invoice.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Expense Type Entity
 * Represents a type of expense within a cost center.
 * 
 * Relationships:
 * - CostCenter (1) → (N) ExpenseType
 * - ExpenseType (1) → (N) Invoice
 * 
 * Deletion Rule:
 * When an ExpenseType is deleted, all its Invoices are also deleted.
 */
@Entity
@Table(name = "expense_types")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExpenseType extends BaseEntity {

    @Column(nullable = false)
    private String name;

    @Column(length = 500)
    private String description;

    // The cost center this expense type belongs to
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cost_center_id", nullable = false)
    private CostCenter costCenter;

    // One expense type can have many invoices
    @OneToMany(mappedBy = "expenseType", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<Invoice> invoices = new ArrayList<>();
}
