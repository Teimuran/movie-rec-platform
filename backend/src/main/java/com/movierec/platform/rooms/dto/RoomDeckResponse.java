package com.movierec.platform.rooms.dto;

import com.movierec.platform.rooms.DeckSource;
import com.movierec.platform.rooms.RoomSessionStatus;

import java.util.List;
import java.util.UUID;

public record RoomDeckResponse(
        UUID sessionId,
        String pinCode,
        RoomSessionStatus status,
        DeckSource deckSource,
        Long collectionId,
        List<String> genreFilters,
        long participantCount,
        List<RoomParticipantDto> participants,
        List<DeckCardDto> cards
) {

    public RoomDeckResponse {
        genreFilters = genreFilters == null ? List.of() : List.copyOf(genreFilters);
        participants = participants == null ? List.of() : List.copyOf(participants);
        cards = cards == null ? List.of() : List.copyOf(cards);
    }
}
