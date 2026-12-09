package com.movierec.platform.integration.kinopoisk.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Subset of Kinopoisk Unofficial API responses used as a fallback provider.
 */
public final class KinopoiskDtos {

    private KinopoiskDtos() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Genre(String genre) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Film(
            Long filmId,
            String nameRu,
            String nameEn,
            String year,
            String rating,
            String posterUrl,
            String description,
            List<Genre> genres
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SearchResponse(
            List<Film> films,
            Integer pagesCount,
            Integer searchFilmsCountResult,
            String keyword
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record FilmDetails(
            Long kinopoiskId,
            String nameRu,
            String nameEn,
            String description,
            String year,
            Double ratingKinopoisk,
            String posterUrl,
            List<Genre> genres
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Staff(
            Long staffId,
            String nameRu,
            String nameEn,
            String professionText,
            String posterUrl
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record StaffResponse(List<Staff> items) {
    }
}
