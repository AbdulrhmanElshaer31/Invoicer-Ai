package com.invoice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Email Service
 * Handles sending emails (password reset, notifications, etc.)
 * NOTE: This is a simple implementation. Configure SMTP for real email sending.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    // In a real application, inject JavaMailSender here
    // private final JavaMailSender mailSender;

    /**
     * Send password reset email
     * NOTE: This is a mock implementation. In production, use actual email sending.
     */
    public void sendPasswordResetEmail(String email, String resetToken) {
        // Build reset link
        String resetLink = "http://localhost:3000/reset-password?token=" + resetToken;

        // Log the reset link (for development/testing)
        log.info("========================================");
        log.info("PASSWORD RESET EMAIL");
        log.info("To: {}", email);
        log.info("Reset Link: {}", resetLink);
        log.info("Token: {}", resetToken);
        log.info("========================================");

        // In production, send actual email:
        /*
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(email);
        message.setSubject("Password Reset Request");
        message.setText("Click the link to reset your password: " + resetLink);
        mailSender.send(message);
        */
    }

    /**
     * Send invoice notification email
     */
    public void sendInvoiceNotification(String email, String invoiceName, String message) {
        log.info("========================================");
        log.info("INVOICE NOTIFICATION EMAIL");
        log.info("To: {}", email);
        log.info("Invoice: {}", invoiceName);
        log.info("Message: {}", message);
        log.info("========================================");
    }
}
