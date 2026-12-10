package com.movierec.platform.rooms.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.movierec.platform.catalog.dto.MovieDetailsDto;
import com.movierec.platform.rooms.DeckSource;
import com.movierec.platform.rooms.RoomSessionStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record RoomStateResponse(
        UUID sessionId,
        String pinCode,
        UUID hostUserId,
        RoomSessionStatus status,
        DeckSource deckSource,
        Long collectionId,
        List<String> genreFilters,
        Instant expiresAt,
        List<RoomParticipantDto> participants,
        long totalDeckSize,
        boolean matchAchieved,
        MovieDetailsDto matchedMovie
) {

    public RoomStateResponse {
        genreFilters = genreFilters == null ? List.of() : List.copyOf(genreFilters);
        participants = participants == null ? List.of() : List.copyOf(participants);
    }
}
