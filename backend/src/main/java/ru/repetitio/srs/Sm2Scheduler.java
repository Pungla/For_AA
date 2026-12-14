package ru.repetitio.srs;

import org.springframework.stereotype.Component;
import ru.repetitio.model.CardStatus;
import ru.repetitio.model.Rating;

import java.util.EnumMap;
import java.util.Map;

/**
 * Расчёт следующего интервала повторения. Основа - алгоритм SM-2 (SuperMemo 2),
 * переделанный под четыре кнопки оценки.
 *
 * <p>Первое успешное повторение даёт фиксированный интервал из настроек пользователя
 * (по умолчанию "сложно" - 1 день, "хорошо" - 3 дня, "легко" - 7 дней). Дальше текущий интервал
 * умножается: на 1.2 при "сложно", на коэффициент лёгкости при "хорошо" и на коэффициент * 1.3
 * при "легко". Ответ "не помню" возвращает карточку на повтор через несколько минут
 * (по умолчанию 10) и начинает цепочку заново.</p>
 */
@Component
public class Sm2Scheduler {

    public static final double MIN_EASE = 1.3;
    public static final int MAX_INTERVAL_DAYS = 365;
    // с интервала в три недели считаем слово выученным
    public static final int LEARNED_INTERVAL_DAYS = 21;

    static final int MINUTES_PER_DAY = 24 * 60;

    private static final double HARD_MULTIPLIER = 1.2;
    private static final double EASY_BONUS = 1.3;

    public CardState next(CardState card, Rating rating) {
        return next(card, rating, Intervals.DEFAULT);
    }

    public CardState next(CardState card, Rating rating, Intervals intervals) {
        if (rating == Rating.AGAIN) {
            return forgotten(card, intervals);
        }

        int days = card.repetitions() == 0 ? firstInterval(rating, intervals) : nextInterval(card, rating);
        days = Math.min(days, MAX_INTERVAL_DAYS);

        // интервал считается по старому коэффициенту, новый пригодится в следующий раз
        double ease = card.easeFactor();
        if (rating == Rating.HARD) {
            ease = Math.max(MIN_EASE, ease - 0.15);
        } else if (rating == Rating.EASY) {
            ease += 0.15;
        }

        CardStatus status = days >= LEARNED_INTERVAL_DAYS ? CardStatus.LEARNED : CardStatus.REVIEW;
        return new CardState(status, days * MINUTES_PER_DAY, card.repetitions() + 1, round(ease), card.lapses());
    }

    /**
     * Интервалы для всех четырёх кнопок - показываются под кнопками в режиме обучения.
     */
    public Map<Rating, Integer> preview(CardState card, Intervals intervals) {
        Map<Rating, Integer> result = new EnumMap<>(Rating.class);
        for (Rating rating : Rating.values()) {
            result.put(rating, next(card, rating, intervals).intervalMinutes());
        }
        return result;
    }

    private CardState forgotten(CardState card, Intervals intervals) {
        // забыть уже выученную карточку хуже, чем ошибиться в новой: только тогда снижаем коэффициент
        boolean lapse = card.status() == CardStatus.REVIEW || card.status() == CardStatus.LEARNED;
        double ease = lapse ? Math.max(MIN_EASE, card.easeFactor() - 0.2) : card.easeFactor();
        int lapses = lapse ? card.lapses() + 1 : card.lapses();
        return new CardState(CardStatus.LEARNING, intervals.againMinutes(), 0, round(ease), lapses);
    }

    private int firstInterval(Rating rating, Intervals intervals) {
        return switch (rating) {
            case HARD -> intervals.hardDays();
            case GOOD -> intervals.goodDays();
            case EASY -> intervals.easyDays();
            case AGAIN -> throw new IllegalArgumentException("AGAIN is handled separately");
        };
    }

    private int nextInterval(CardState card, Rating rating) {
        double current = Math.max(1.0, (double) card.intervalMinutes() / MINUTES_PER_DAY);
        double multiplier = switch (rating) {
            case HARD -> HARD_MULTIPLIER;
            case GOOD -> card.easeFactor();
            case EASY -> card.easeFactor() * EASY_BONUS;
            case AGAIN -> throw new IllegalArgumentException("AGAIN is handled separately");
        };
        int days = (int) Math.round(current * multiplier);
        // при правильном ответе интервал должен вырасти хотя бы на день
        return Math.max(days, (int) current + 1);
    }

    private static double round(double value) {
        return Math.round(value * 100) / 100.0;
    }
}
