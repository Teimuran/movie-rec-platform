package com.movierec.platform.integration.kinopoisk;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Kinopoisk Unofficial API configuration (fallback provider). Calls are also
 * guarded by {@code DailyQuotaManager}.
 */
@ConfigurationProperties(prefix = "app.kinopoisk")
public record KinopoiskProperties(
        String baseUrl,
        String apiKey,
        int connectTimeoutMs,
        int readTimeoutMs
) {

    public KinopoiskProperties {
        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = "https://kinopoiskapiunofficial.tech";
        }
        if (connectTimeoutMs <= 0) {
            connectTimeoutMs = 3000;
        }
        if (readTimeoutMs <= 0) {
            readTimeoutMs = 5000;
        }
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }
}
