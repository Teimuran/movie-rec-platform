package com.movierec.platform.recommendation.dto;

import java.util.List;

public record RecommendationResponse(
        List<RecommendationItemDto> recommendations,
        boolean coldStart
) {

    public RecommendationResponse {
        recommendations = recommendations == null ? List.of() : List.copyOf(recommendations);
    }
}
