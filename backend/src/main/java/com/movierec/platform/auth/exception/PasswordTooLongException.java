package com.movierec.platform.auth.exception;

/**
 * Raised when a password cannot be safely processed by BCrypt (the UTF-8
 * representation exceeds the algorithm's 72-byte input limit).
 */
public class PasswordTooLongException extends RuntimeException {

    public PasswordTooLongException() {
        super("Password must not exceed 72 bytes when UTF-8 encoded");
    }
}
