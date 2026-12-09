package com.movierec.platform.catalog.dto;

import java.util.List;

public record CollectionDto(
        Long id,
        String name,
        List<MovieSummaryDto> movies
) {

    public CollectionDto {
        movies = movies == null ? List.of() : List.copyOf(movies);
    }
}
