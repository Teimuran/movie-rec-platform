package com.movierec.platform.tracking.dto;

import java.time.Instant;
import java.util.UUID;

public record MovieReviewResponse(
        UUID id,
        Long movieId,
        UUID userId,
        String authorNickname,
        Short rating,
        String content,
        Instant createdAt
) {
}
