package com.movierec.platform.catalog.dto;

import java.util.List;

/**
 * Categorized crew payload stored in {@code movie_credits.crew_data} (JSONB).
 */
public record CrewDataDto(
        List<DirectorDto> directors,
        List<CrewMemberDto> writers,
        List<CrewMemberDto> producers,
        List<CrewMemberDto> composers,
        List<CrewMemberDto> camera
) {

    public CrewDataDto {
        directors = directors == null ? List.of() : List.copyOf(directors);
        writers = writers == null ? List.of() : List.copyOf(writers);
        producers = producers == null ? List.of() : List.copyOf(producers);
        composers = composers == null ? List.of() : List.copyOf(composers);
        camera = camera == null ? List.of() : List.copyOf(camera);
    }

    public static CrewDataDto empty() {
        return new CrewDataDto(List.of(), List.of(), List.of(), List.of(), List.of());
    }
}
