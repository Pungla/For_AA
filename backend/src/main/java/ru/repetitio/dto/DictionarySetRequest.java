package ru.repetitio.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DictionarySetRequest(
        @NotBlank(message = "Выберите язык словаря")
        String language,

        @NotBlank(message = "Выберите язык перевода")
        String nativeLanguage,

        @NotBlank(message = "Введите название")
        @Size(max = 100, message = "Не больше 100 символов")
        String title,

        @Size(max = 500, message = "Не больше 500 символов")
        String description,

        @Size(max = 10, message = "Не больше 10 символов")
        String level
) {
}
