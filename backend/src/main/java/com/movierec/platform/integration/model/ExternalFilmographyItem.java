package com.movierec.platform.integration.model;

import java.math.BigDecimal;

public record ExternalFilmographyItem(
        Long id,
        String title,
        String originalTitle,
        Short releaseYear,
        BigDecimal rating,
        String posterPath,
        String role
) {
}
