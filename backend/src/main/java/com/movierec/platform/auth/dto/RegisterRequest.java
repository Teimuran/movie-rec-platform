package com.movierec.platform.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Email обязателен для заполнения")
        @Email(message = "Некорректный email")
        @Size(max = 255, message = "Email не должен превышать 255 символов")
        String email,

        @NotBlank(message = "Пароль обязателен для заполнения")
        @Size(min = 8, max = 72, message = "Пароль должен содержать от 8 до 72 символов")
        String password,

        @NotBlank(message = "Никнейм обязателен для заполнения")
        @Size(max = 100, message = "Никнейм не должен превышать 100 символов")
        String nickname
) {
}
