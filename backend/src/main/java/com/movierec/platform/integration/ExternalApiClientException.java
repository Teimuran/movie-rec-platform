package com.movierec.platform.integration;

/**
 * Non-retryable 4xx response (bad request, unauthorised, not found).
 */
public class ExternalApiClientException extends ExternalApiException {

    public ExternalApiClientException(String message) {
        super(message);
    }

    public ExternalApiClientException(String message, Throwable cause) {
        super(message, cause);
    }
}
