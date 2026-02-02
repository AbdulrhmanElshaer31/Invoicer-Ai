package com.invoice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * Base Entity Class
 * Contains common fields for all entities:
 * - id: unique identifier
 * - createdAt: when the record was created
 * - updatedAt: when the record was last updated
 * - deleted: soft delete flag (true = deleted, false = active)
 */
@MappedSuperclass
@Getter
@Setter
public abstract class BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // Soft delete flag - when true, record is considered deleted
    @Column(name = "deleted", nullable = false)
    private boolean deleted = false;
}
