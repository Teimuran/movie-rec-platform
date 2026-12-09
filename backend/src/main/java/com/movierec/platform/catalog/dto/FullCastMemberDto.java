package com.movierec.platform.catalog.dto;

/**
 * Full cast entry stored in {@code movie_credits.cast_data} (JSONB, TOASTed).
 */
public record FullCastMemberDto(
        Long id,
        String name,
        String character,
        String photo,
        Integer order
) {
}
