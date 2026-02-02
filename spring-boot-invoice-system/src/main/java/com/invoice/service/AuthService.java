package com.invoice.service;

import com.invoice.dto.request.*;
import com.invoice.dto.response.AuthResponse;
import com.invoice.entity.User;
import com.invoice.exception.BadRequestException;
import com.invoice.exception.ResourceNotFoundException;
import com.invoice.repository.UserRepository;
import com.invoice.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Authentication Service
 * Handles user registration, login, and password reset.
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final EmailService emailService;

    /**
     * Register a new user
     */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // Check if email already exists
        if (userRepository.existsByEmailAndDeletedFalse(request.getEmail())) {
            throw new BadRequestException("Email already registered");
        }

        // Create new user
        User user = User.builder()
                .email(request.getEmail().toLowerCase().trim())
                .password(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName().trim())
                .phoneNumber(request.getPhoneNumber())
                .build();

        // Save user
        user = userRepository.save(user);

        // Generate JWT token
        String token = tokenProvider.generateToken(user.getId(), user.getEmail());

        // Return auth response
        return AuthResponse.of(token, user.getId(), user.getEmail(), user.getFullName());
    }

    /**
     * Login user
     */
    public AuthResponse login(LoginRequest request) {
        // Find user by email
        User user = userRepository.findByEmailAndDeletedFalse(request.getEmail().toLowerCase().trim())
                .orElseThrow(() -> new BadRequestException("Invalid email or password"));

        // Verify password
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BadRequestException("Invalid email or password");
        }

        // Generate JWT token
        String token = tokenProvider.generateToken(user.getId(), user.getEmail());

        // Return auth response
        return AuthResponse.of(token, user.getId(), user.getEmail(), user.getFullName());
    }

    /**
     * Send password reset email
     */
    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        // Find user by email
        User user = userRepository.findByEmailAndDeletedFalse(request.getEmail().toLowerCase().trim())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + request.getEmail()));

        // Generate reset token
        String resetToken = UUID.randomUUID().toString();
        user.setResetToken(resetToken);
        userRepository.save(user);

        // Send reset email (in real app, this would send actual email)
        emailService.sendPasswordResetEmail(user.getEmail(), resetToken);
    }

    /**
     * Reset password using token
     */
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        // Find user by reset token
        User user = userRepository.findByResetTokenAndDeletedFalse(request.getToken())
                .orElseThrow(() -> new BadRequestException("Invalid or expired reset token"));

        // Update password
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setResetToken(null);  // Clear reset token
        userRepository.save(user);
    }
}
