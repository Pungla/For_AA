package ru.repetitio.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DeckRequest(
        @NotBlank(message = "Введите название набора")
        @Size(max = 100, message = "Не больше 100 символов")
        String title,

        @Size(max = 500, message = "Не больше 500 символов")
        String description
) {
}
