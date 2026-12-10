package com.movierec.platform.rooms.dto;

import com.movierec.platform.rooms.DeckSource;
import com.movierec.platform.rooms.RoomSessionStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Room details returned after creation or an idempotent join.
 */
public record RoomResponse(
        UUID sessionId,
        String pinCode,
        UUID hostUserId,
        DeckSource deckSource,
        Long collectionId,
        List<String> genreFilters,
        RoomSessionStatus status,
        Instant expiresAt,
        List<RoomParticipantDto> participants,
        long deckSize
) {

    public RoomResponse {
        genreFilters = genreFilters == null ? List.of() : List.copyOf(genreFilters);
        participants = participants == null ? List.of() : List.copyOf(participants);
    }
}
