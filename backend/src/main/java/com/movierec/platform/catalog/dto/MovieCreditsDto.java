package com.movierec.platform.catalog.dto;

import java.util.List;

public record MovieCreditsDto(
        Long movieId,
        List<FullCastMemberDto> cast,
        CrewDataDto crew
) {

    public MovieCreditsDto {
        cast = cast == null ? List.of() : List.copyOf(cast);
        crew = crew == null ? CrewDataDto.empty() : crew;
    }
}
