package ru.repetitio.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CardRequest(
        @NotBlank(message = "Введите слово или выражение")
        @Size(max = 200, message = "Не больше 200 символов")
        String word,

        @NotBlank(message = "Введите перевод")
        @Size(max = 300, message = "Не больше 300 символов")
        String translation,

        @Size(max = 100, message = "Не больше 100 символов")
        String transcription,

        @Size(max = 500, message = "Не больше 500 символов")
        String example,

        Long deckId
) {
}
