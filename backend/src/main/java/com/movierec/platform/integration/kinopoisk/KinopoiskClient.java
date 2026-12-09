package com.movierec.platform.integration.kinopoisk;

import com.movierec.platform.integration.ExternalApiClientException;
import com.movierec.platform.integration.ExternalApiException;
import com.movierec.platform.integration.ExternalApiServerException;
import com.movierec.platform.integration.ExternalApiUnavailableException;
import com.movierec.platform.integration.QuotaExhaustedException;
import com.movierec.platform.integration.kinopoisk.dto.KinopoiskDtos;
import com.movierec.platform.resilience.DailyQuotaManager;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Kinopoisk Unofficial API client (fallback provider), additionally guarded by
 * {@link DailyQuotaManager}. When no key is configured or the online budget is
 * exhausted, the client fails fast and services use the local PostgreSQL cache.
 */
@Component
@Slf4j
public class KinopoiskClient {

    private final KinopoiskProperties properties;
    private final DailyQuotaManager quotaManager;
    private final RestClient restClient;

    public KinopoiskClient(KinopoiskProperties properties, DailyQuotaManager quotaManager) {
        this.properties = properties;
        this.quotaManager = quotaManager;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(properties.connectTimeoutMs());
        requestFactory.setReadTimeout(properties.readTimeoutMs());
        this.restClient = RestClient.builder()
                .baseUrl(properties.baseUrl())
                .requestFactory(requestFactory)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    public boolean isConfigured() {
        return properties.isConfigured();
    }

    @CircuitBreaker(name = "kinopoisk")
    @RateLimiter(name = "kinopoisk")
    @Retry(name = "kinopoisk")
    public List<KinopoiskDtos.Film> searchMovies(String query, int page) {
        ensureAvailable();
        try {
            KinopoiskDtos.SearchResponse response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/v2.1/films/search-by-keyword")
                            .queryParam("keyword", query)
                            .queryParam("page", page)
                            .build())
                    .header("X-API-KEY", properties.apiKey())
                    .retrieve()
                    .body(KinopoiskDtos.SearchResponse.class);
            return response == null || response.films() == null ? List.of() : response.films();
        } catch (RestClientResponseException ex) {
            throw mapException(ex, "Kinopoisk search failed");
        }
    }

    @CircuitBreaker(name = "kinopoisk")
    @RateLimiter(name = "kinopoisk")
    @Retry(name = "kinopoisk")
    public Optional<KinopoiskDtos.FilmDetails> fetchFilm(long kinopoiskId) {
        ensureAvailable();
        try {
            KinopoiskDtos.FilmDetails film = restClient.get()
                    .uri("/api/v2.2/films/{id}", kinopoiskId)
                    .header("X-API-KEY", properties.apiKey())
                    .retrieve()
                    .body(KinopoiskDtos.FilmDetails.class);
            return Optional.ofNullable(film);
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 404) {
                return Optional.empty();
            }
            throw mapException(ex, "Kinopoisk film fetch failed");
        }
    }

    @CircuitBreaker(name = "kinopoisk")
    @RateLimiter(name = "kinopoisk")
    @Retry(name = "kinopoisk")
    public List<KinopoiskDtos.Staff> fetchStaff(long kinopoiskId) {
        ensureAvailable();
        try {
            KinopoiskDtos.StaffResponse response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/v2.1/staff")
                            .queryParam("filmId", kinopoiskId)
                            .build())
                    .header("X-API-KEY", properties.apiKey())
                    .retrieve()
                    .body(KinopoiskDtos.StaffResponse.class);
            return response == null || response.items() == null ? List.of() : response.items();
        } catch (RestClientResponseException ex) {
            throw mapException(ex, "Kinopoisk staff fetch failed");
        }
    }

    public Map<String, Integer> quotaSnapshot() {
        return Map.of(
                "used", quotaManager.usedToday(),
                "remainingOnline", quotaManager.remainingOnline(),
                "remainingTotal", quotaManager.remainingTotal());
    }

    private void ensureAvailable() {
        if (!properties.isConfigured()) {
            throw new ExternalApiUnavailableException("Kinopoisk API key is not configured");
        }
        if (!quotaManager.tryAcquireOnline()) {
            throw new QuotaExhaustedException("Дневная квота Kinopoisk исчерпана");
        }
    }

    private ExternalApiException mapException(RestClientResponseException ex, String message) {
        if (ex.getStatusCode().is5xxServerError()) {
            return new ExternalApiServerException(message + ": " + ex.getStatusCode(), ex);
        }
        log.warn("{}: {} {}", message, ex.getStatusCode(), ex.getResponseBodyAsString());
        return new ExternalApiClientException(message + ": " + ex.getStatusCode(), ex);
    }
}
