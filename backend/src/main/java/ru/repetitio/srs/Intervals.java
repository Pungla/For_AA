package ru.repetitio.srs;

import ru.repetitio.model.UserSettings;

/**
 * Интервалы первого повторения: через сколько вернётся карточка
 * после ответа «Не помню» (в минутах) и «Сложно», «Хорошо», «Легко» (в днях).
 * Пользователь может поменять их в настройках.
 */
public record Intervals(int againMinutes, int hardDays, int goodDays, int easyDays) {

    public static final Intervals DEFAULT = new Intervals(10, 1, 3, 7);

    public static Intervals of(UserSettings settings) {
        return new Intervals(settings.getAgainMinutes(), settings.getHardDays(),
                settings.getGoodDays(), settings.getEasyDays());
    }
}
