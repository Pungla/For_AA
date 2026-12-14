package ru.repetitio.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProfileRequest(
        @Size(max = 100, message = "Слишком длинное имя")
        String name,

        @NotBlank(message = "Выберите родной язык")
        String nativeLanguage,

        @NotBlank(message = "Выберите изучаемый язык")
        String targetLanguage
) {
}
