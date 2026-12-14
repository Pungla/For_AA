package ru.repetitio.dto;

/**
 * added - новые карточки, moved - карточки, которые уже были у пользователя без набора
 * и теперь перенесены в набор словаря, skipped - слова, уже лежащие в других наборах.
 */
public record ImportResultDto(DeckDto deck, int added, int moved, int skipped) {
}
