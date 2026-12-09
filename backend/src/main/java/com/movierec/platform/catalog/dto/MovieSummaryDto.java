package com.movierec.platform.catalog.dto;

import java.math.BigDecimal;

public record MovieSummaryDto(
        Long id,
        String title,
        String originalTitle,
        Short releaseYear,
        BigDecimal rating,
        String posterUrl,
        String director
) {
}
