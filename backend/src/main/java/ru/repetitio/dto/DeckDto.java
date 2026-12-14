package ru.repetitio.dto;

import ru.repetitio.model.Deck;

import java.time.Instant;

public record DeckDto(Long id, String title, String description, String language, Long sourceSetId,
                      long cardCount, long dueCount, Instant createdAt) {

    public static DeckDto from(Deck deck, long cardCount, long dueCount) {
        return new DeckDto(deck.getId(), deck.getTitle(), deck.getDescription(), deck.getLanguage(),
                deck.getSourceSetId(), cardCount, dueCount, deck.getCreatedAt());
    }
}
