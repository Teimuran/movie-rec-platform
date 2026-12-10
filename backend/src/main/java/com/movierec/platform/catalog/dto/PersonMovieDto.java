package com.movierec.platform.catalog.dto;

import java.math.BigDecimal;

public record PersonMovieDto(
        Long id,
        String title,
        String originalTitle,
        Short releaseYear,
        BigDecimal rating,
        String posterUrl,
        String role,
        String userStatus,
        Short userRating
) {
}
