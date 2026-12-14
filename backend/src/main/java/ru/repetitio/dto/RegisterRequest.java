package ru.repetitio.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Введите email")
        @Email(message = "Некорректный email")
        @Size(max = 255, message = "Слишком длинный email")
        String email,

        @NotBlank(message = "Введите пароль")
        @Size(min = 6, max = 100, message = "Пароль должен быть от 6 до 100 символов")
        String password,

        @Size(max = 100, message = "Слишком длинное имя")
        String name,

        String nativeLanguage,

        String targetLanguage,

        String timezone
) {
}
