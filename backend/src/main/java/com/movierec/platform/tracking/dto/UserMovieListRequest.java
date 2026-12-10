package com.movierec.platform.tracking.dto;

import com.movierec.platform.tracking.MovieListStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record UserMovieListRequest(
        @NotNull(message = "Идентификатор фильма обязателен")
        @Positive(message = "Идентификатор фильма должен быть положительным")
        Long movieId,

        @NotNull(message = "Статус списка обязателен")
        MovieListStatus status,

        @Min(value = 1, message = "Оценка должна быть от 1 до 10")
        @Max(value = 10, message = "Оценка должна быть от 1 до 10")
        Short rating,

        @Size(max = 2000, message = "Заметка не должна превышать 2000 символов")
        String review
) {
}
