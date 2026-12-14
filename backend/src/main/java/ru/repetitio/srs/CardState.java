package ru.repetitio.srs;

import ru.repetitio.model.CardStatus;

/**
 * Состояние карточки, которое нужно алгоритму. Отделено от сущности Card,
 * чтобы алгоритм можно было проверять без базы данных.
 */
public record CardState(CardStatus status, int intervalMinutes, int repetitions, double easeFactor, int lapses) {
}
