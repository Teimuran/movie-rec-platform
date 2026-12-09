package com.movierec.platform.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "Email обязателен для заполнения")
        @Email(message = "Некорректный email")
        String email,

        @NotBlank(message = "Пароль обязателен для заполнения")
        String password
) {
}
