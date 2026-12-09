package com.movierec.platform.integration.tmdb;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * TMDB API v3 configuration. The API key is optional: when absent, the platform
 * runs in offline/degraded mode using the local PostgreSQL catalog.
 */
@ConfigurationProperties(prefix = "app.tmdb")
public record TmdbProperties(
        String baseUrl,
        String apiKey,
        String language,
        String imageBaseUrl,
        int connectTimeoutMs,
        int readTimeoutMs
) {

    public TmdbProperties {
        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = "https://api.themoviedb.org/3";
        }
        if (language == null || language.isBlank()) {
            language = "ru-RU";
        }
        if (imageBaseUrl == null || imageBaseUrl.isBlank()) {
            imageBaseUrl = "https://image.tmdb.org/t/p/";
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
