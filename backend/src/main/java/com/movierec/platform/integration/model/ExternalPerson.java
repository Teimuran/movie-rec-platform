package com.movierec.platform.integration.model;

import java.util.List;

public record ExternalPerson(
        Long id,
        String name,
        String photoPath,
        String biography,
        String birthday,
        String knownForDepartment,
        List<ExternalFilmographyItem> filmography
) {

    public ExternalPerson {
        filmography = filmography == null ? List.of() : List.copyOf(filmography);
    }
}
