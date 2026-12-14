package ru.repetitio.dto;

import ru.repetitio.model.CardStatus;
import ru.repetitio.model.Rating;

import java.time.Instant;
import java.util.Map;

/**
 * Карточка в очереди обучения. intervals - через сколько минут она вернётся
 * при каждой из оценок, чтобы показать это на кнопках.
 */
public record StudyCardDto(Long id, String word, String translation, String transcription, String example,
                           Long deckId, CardStatus status, int repetitionCount, Instant nextReviewAt,
                           Map<Rating, Integer> intervals) {
}
