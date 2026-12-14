package ru.repetitio.util;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PluralTest {

    @ParameterizedTest
    @CsvSource({
            "0, 0 карточек",
            "1, 1 карточка",
            "2, 2 карточки",
            "4, 4 карточки",
            "5, 5 карточек",
            "11, 11 карточек",
            "14, 14 карточек",
            "21, 21 карточка",
            "22, 22 карточки",
            "111, 111 карточек"
    })
    void cards(long n, String expected) {
        assertEquals(expected, Plural.cards(n));
    }

    @ParameterizedTest
    @CsvSource({
            "1, 1 карточку",
            "3, 3 карточки",
            "7, 7 карточек",
            "31, 31 карточку"
    })
    void cardsAccusative(long n, String expected) {
        assertEquals(expected, Plural.cardsAccusative(n));
    }

    @ParameterizedTest
    @CsvSource({"1, 1 день", "3, 3 дня", "12, 12 дней", "25, 25 дней"})
    void days(long n, String expected) {
        assertEquals(expected, Plural.days(n));
    }
}
