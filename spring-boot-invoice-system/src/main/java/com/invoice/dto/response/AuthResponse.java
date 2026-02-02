package com.invoice.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Auth Response DTO
 * Returned after successful login/register with JWT token.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {

    private String token;           // JWT access token
    private String tokenType;       // Token type (Bearer)
    private Long userId;            // User ID
    private String email;           // User email
    private String fullName;        // User full name

    // Factory method for creating auth response
    public static AuthResponse of(String token, Long userId, String email, String fullName) {
        return AuthResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .userId(userId)
                .email(email)
                .fullName(fullName)
                .build();
    }
}
