package com.movierec.platform.catalog.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;
import java.util.List;

/**
 * Full movie card payload. Trailer and cast photos stay as raw relative paths /
 * YouTube ids so the SPA can address CDN media directly.
 */
@JsonInclude(JsonInclude.Include.ALWAYS)
public record MovieDetailsDto(
        Long id,
        String title,
        String originalTitle,
        Short releaseYear,
        String posterUrl,
        String trailerYoutubeId,
        BigDecimal rating,
        String ageRating,
        String director,
        Long collectionId,
        String collectionName,
        List<String> genres,
        String overview,
        List<CastMemberPreviewDto> topCast
) {

    public MovieDetailsDto {
        genres = genres == null ? List.of() : List.copyOf(genres);
        topCast = topCast == null ? List.of() : List.copyOf(topCast);
    }
}
