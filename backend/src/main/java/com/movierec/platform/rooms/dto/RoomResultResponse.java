package com.movierec.platform.rooms.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.movierec.platform.catalog.dto.MovieDetailsDto;
import com.movierec.platform.rooms.RoomSessionStatus;

import java.time.Instant;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record RoomResultResponse(
        UUID sessionId,
        String pinCode,
        RoomSessionStatus status,
        Instant matchedAt,
        MovieDetailsDto matchedMovie
) {
}
