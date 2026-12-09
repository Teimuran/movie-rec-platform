package com.movierec.platform.integration;

/**
 * Transient 5xx/timeout failure that is safe to retry.
 */
public class ExternalApiServerException extends ExternalApiException {

    public ExternalApiServerException(String message) {
        super(message);
    }

    public ExternalApiServerException(String message, Throwable cause) {
        super(message, cause);
    }
}
