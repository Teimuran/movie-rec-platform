package com.movierec.platform.auth.exception;

/**
 * Raised when a password cannot be safely processed by BCrypt (the UTF-8
 * representation exceeds the algorithm's 72-byte input limit).
 */
public class PasswordTooLongException extends RuntimeException {

    public PasswordTooLongException() {
        super("Пароль не должен превышать 72 байта в кодировке UTF-8");
    }
}
