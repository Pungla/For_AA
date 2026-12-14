package ru.repetitio.util;

/**
 * Склонение существительных после числительных: 1 карточка, 2 карточки, 5 карточек.
 */
public final class Plural {

    private Plural() {
    }

    public static String choose(long n, String one, String few, String many) {
        long n100 = Math.abs(n) % 100;
        long n10 = n100 % 10;
        if (n100 >= 11 && n100 <= 14) {
            return many;
        }
        if (n10 == 1) {
            return one;
        }
        if (n10 >= 2 && n10 <= 4) {
            return few;
        }
        return many;
    }

    public static String cards(long n) {
        return n + " " + choose(n, "карточка", "карточки", "карточек");
    }

    // винительный падеж: "повторить 1 карточку"
    public static String cardsAccusative(long n) {
        return n + " " + choose(n, "карточку", "карточки", "карточек");
    }

    public static String days(long n) {
        return n + " " + choose(n, "день", "дня", "дней");
    }
}
