package ru.repetitio.dto;

import ru.repetitio.model.Card;
import ru.repetitio.model.CardStatus;

import java.time.Instant;

public record CardDto(Long id, String word, String translation, String transcription, String example, Long deckId,
                      CardStatus status, Instant createdAt, Instant nextReviewAt, Instant lastReviewAt,
                      int intervalMinutes, int repetitionCount, double easeFactor, int lapses) {

    public static CardDto from(Card card) {
        return new CardDto(card.getId(), card.getWord(), card.getTranslation(), card.getTranscription(),
                card.getExample(), card.getDeckId(), card.getStatus(), card.getCreatedAt(), card.getNextReviewAt(),
                card.getLastReviewAt(), card.getIntervalMinutes(), card.getRepetitionCount(),
                card.getEaseFactor(), card.getLapses());
    }
}
