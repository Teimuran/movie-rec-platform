package com.movierec.platform.tracking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record OnboardingGenresRequest(
        @NotEmpty(message = "Выберите хотя бы один любимый жанр")
        @Size(max = 20, message = "Можно выбрать не более 20 жанров")
        List<
                @NotBlank(message = "Жанр не должен быть пустым")
                @Size(max = 50, message = "Название жанра не должно превышать 50 символов")
                        String> preferredGenres
) {
}
