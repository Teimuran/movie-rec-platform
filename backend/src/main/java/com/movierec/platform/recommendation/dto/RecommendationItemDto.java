package com.movierec.platform.recommendation.dto;

import java.math.BigDecimal;
import java.util.List;

public record RecommendationItemDto(
        Long id,
        String title,
        String originalTitle,
        Short releaseYear,
        BigDecimal rating,
        String posterUrl,
        List<String> genres,
        String director,
        double matchScore,
        String matchReason
) {

    public RecommendationItemDto {
        genres = genres == null ? List.of() : List.copyOf(genres);
    }
}
