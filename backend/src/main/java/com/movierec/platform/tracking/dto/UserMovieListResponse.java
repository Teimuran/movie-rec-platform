package com.movierec.platform.tracking.dto;

import com.movierec.platform.tracking.MovieListStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record UserMovieListResponse(
        UUID interactionId,
        Long movieId,
        String title,
        String originalTitle,
        Short releaseYear,
        String posterUrl,
        BigDecimal movieRating,
        List<String> genres,
        String director,
        MovieListStatus status,
        String statusLabel,
        Short userRating,
        String review,
        Instant updatedAt
) {

    public UserMovieListResponse {
        genres = genres == null ? List.of() : List.copyOf(genres);
    }
}
