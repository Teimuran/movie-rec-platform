package com.movierec.platform.catalog.dto;

/**
 * Compact cast entry stored in {@code cached_movies.top_cast} (JSONB) and shown
 * on movie cards/details.
 */
public record CastMemberPreviewDto(
        Long id,
        String name,
        String character,
        String photo
) {
}
