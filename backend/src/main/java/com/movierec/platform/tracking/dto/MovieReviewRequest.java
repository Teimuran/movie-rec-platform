package com.movierec.platform.tracking.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MovieReviewRequest(
        @NotBlank(message = "Текст отзыва обязателен")
        @Size(max = 4000, message = "Отзыв не должен превышать 4000 символов")
        String content,

        @Min(value = 1, message = "Оценка должна быть от 1 до 10")
        @Max(value = 10, message = "Оценка должна быть от 1 до 10")
        Short rating
) {
}
