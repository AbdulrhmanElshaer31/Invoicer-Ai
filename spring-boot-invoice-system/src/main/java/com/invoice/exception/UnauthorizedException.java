package com.invoice.exception;

/**
 * Unauthorized Exception
 * Thrown when user is not authorized to access a resource.
 */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
