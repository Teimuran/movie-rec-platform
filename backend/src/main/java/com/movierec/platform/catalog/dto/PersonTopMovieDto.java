package com.movierec.platform.catalog.dto;

public record PersonTopMovieDto(
        Long id,
        String title,
        Short releaseYear,
        String role
) {
}
