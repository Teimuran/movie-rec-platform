package com.movierec.platform.rooms.dto;

import com.movierec.platform.rooms.VoteType;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record VoteRequest(
        @NotNull(message = "Идентификатор карточки колоды обязателен")
        UUID deckMovieId,

        @NotNull(message = "Тип голоса обязателен")
        VoteType vote
) {
}
