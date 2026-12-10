package com.movierec.platform.rooms.dto;

import com.movierec.platform.rooms.DeckSource;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateRoomRequest(
        @NotNull(message = "Источник колоды обязателен")
        DeckSource deckSource,

        @Positive(message = "Идентификатор подборки должен быть положительным")
        Long collectionId,

        @Size(max = 10, message = "Можно указать не более 10 жанровых фильтров")
        List<
                @NotBlank(message = "Жанровый фильтр не должен быть пустым")
                @Size(max = 50, message = "Жанровый фильтр не должен превышать 50 символов")
                        String> genreFilters
) {

    public CreateRoomRequest {
        genreFilters = genreFilters == null ? List.of() : List.copyOf(genreFilters);
    }
}
