package com.movierec.platform.rooms.dto;

import java.time.Instant;
import java.util.UUID;

public record RoomParticipantDto(
        UUID participantId,
        UUID userId,
        String nickname,
        Instant joinedAt
) {
}
