package com.movierec.platform.integration;

/**
 * Raised when the Kinopoisk fallback budget is exhausted for the current UTC day.
 */
public class QuotaExhaustedException extends ExternalApiUnavailableException {

    public QuotaExhaustedException(String message) {
        super(message);
    }
}
