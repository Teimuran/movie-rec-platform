package com.movierec.platform.catalog.dto;

import java.util.List;

public record PersonDetailsDto(
        Long id,
        String name,
        String photoUrl,
        String biography,
        String birthday,
        String knownForDepartment,
        List<PersonTopMovieDto> topMovies
) {

    public PersonDetailsDto {
        topMovies = topMovies == null ? List.of() : List.copyOf(topMovies);
    }
}
