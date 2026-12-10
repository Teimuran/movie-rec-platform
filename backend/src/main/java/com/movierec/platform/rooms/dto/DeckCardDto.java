package com.movierec.platform.rooms.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.movierec.platform.catalog.dto.CastMemberPreviewDto;
import com.movierec.platform.rooms.VoteType;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record DeckCardDto(
        UUID deckMovieId,
        Short sequenceOrder,
        Long movieId,
        String title,
        String originalTitle,
        Short releaseYear,
        BigDecimal rating,
        String posterUrl,
        String trailerYoutubeId,
        String director,
        List<String> genres,
        String overview,
        List<CastMemberPreviewDto> topCast,
        VoteType myVote
) {

    public DeckCardDto {
        genres = genres == null ? List.of() : List.copyOf(genres);
        topCast = topCast == null ? List.of() : List.copyOf(topCast);
    }
}
