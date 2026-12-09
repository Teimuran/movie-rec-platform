package com.movierec.platform.integration;

/**
 * Raised when an external provider cannot be used (missing key, open circuit,
 * exhausted quota). Services must fall back to PostgreSQL.
 */
public class ExternalApiUnavailableException extends ExternalApiException {

    public ExternalApiUnavailableException(String message) {
        super(message);
    }

    public ExternalApiUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
