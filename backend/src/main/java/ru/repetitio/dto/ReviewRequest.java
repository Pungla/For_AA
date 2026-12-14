package ru.repetitio.dto;

import jakarta.validation.constraints.NotNull;
import ru.repetitio.model.Rating;

import java.time.Instant;

/**
 * reviewedAt передаётся только при синхронизации ответов, данных без интернета.
 */
public record ReviewRequest(
        @NotNull(message = "Не указана карточка")
        Long cardId,

        @NotNull(message = "Не указана оценка")
        Rating rating,

        Instant reviewedAt
) {
}
