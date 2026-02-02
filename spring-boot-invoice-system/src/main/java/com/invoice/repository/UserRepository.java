package com.invoice.repository;

import com.invoice.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * User Repository
 * Handles database operations for User entity.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // Find user by email (for login)
    Optional<User> findByEmailAndDeletedFalse(String email);

    // Check if email exists (for registration)
    boolean existsByEmailAndDeletedFalse(String email);

    // Find user by reset token (for password reset)
    Optional<User> findByResetTokenAndDeletedFalse(String resetToken);

    // Find by ID (excluding deleted)
    Optional<User> findByIdAndDeletedFalse(Long id);
}
