package com.movierec.platform.catalog.seed;

import com.movierec.platform.catalog.dto.CrewDataDto;
import com.movierec.platform.catalog.dto.FullCastMemberDto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Seed file model for {@code seed/catalog-ru.json}.
 */
public record SeedMovie(
        Long id,
        String title,
        String originalTitle,
        String overview,
        Short releaseYear,
        BigDecimal rating,
        String ageRating,
        String posterPath,
        Long collectionId,
        String collectionName,
        List<String> backdrops,
        List<String> genres,
        String trailerYoutubeId,
        List<FullCastMemberDto> cast,
        CrewDataDto crew
) {

    public SeedMovie {
        backdrops = backdrops == null ? List.of() : List.copyOf(backdrops);
        genres = genres == null ? List.of() : List.copyOf(genres);
        cast = cast == null ? List.of() : List.copyOf(cast);
        crew = crew == null ? CrewDataDto.empty() : crew;
    }
}
