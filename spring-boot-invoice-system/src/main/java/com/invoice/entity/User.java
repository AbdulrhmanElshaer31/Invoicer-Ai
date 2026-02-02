package com.invoice.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

/**
 * User Entity
 * Represents a user in the system.
 * Each user can have multiple cost centers.
 * 
 * Relationships:
 * - User (1) → (N) CostCenter
 */
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(name = "phone_number")
    private String phoneNumber;

    // Token for password reset functionality
    @Column(name = "reset_token")
    private String resetToken;

    // One user can have many cost centers
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<CostCenter> costCenters = new ArrayList<>();
}
