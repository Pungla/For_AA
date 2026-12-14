package ru.repetitio.srs;

import org.junit.jupiter.api.Test;
import ru.repetitio.model.Card;
import ru.repetitio.model.CardStatus;
import ru.repetitio.model.Rating;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Sm2SchedulerTest {

    private final Sm2Scheduler scheduler = new Sm2Scheduler();

    @Test
    void firstReviewUsesBaseIntervals() {
        assertEquals(10, scheduler.next(newCard(), Rating.AGAIN).intervalMinutes());
        assertEquals(days(1), scheduler.next(newCard(), Rating.HARD).intervalMinutes());
        assertEquals(days(3), scheduler.next(newCard(), Rating.GOOD).intervalMinutes());
        assertEquals(days(7), scheduler.next(newCard(), Rating.EASY).intervalMinutes());
    }

    @Test
    void intervalGrowsAfterEachSuccessfulReview() {
        CardState card = newCard();
        int previous = 0;
        for (int i = 0; i < 5; i++) {
            card = scheduler.next(card, Rating.GOOD);
            assertTrue(card.intervalMinutes() > previous);
            previous = card.intervalMinutes();
        }
        // при коэффициенте 2.5: 3 -> 8 -> 20 -> 50 -> 125 дней
        assertEquals(days(125), card.intervalMinutes());
        assertEquals(5, card.repetitions());
    }

    @Test
    void harderAnswerGivesShorterInterval() {
        CardState card = scheduler.next(newCard(), Rating.GOOD);

        int hard = scheduler.next(card, Rating.HARD).intervalMinutes();
        int good = scheduler.next(card, Rating.GOOD).intervalMinutes();
        int easy = scheduler.next(card, Rating.EASY).intervalMinutes();

        assertEquals(days(4), hard);
        assertEquals(days(8), good);
        assertEquals(days(10), easy);
    }

    @Test
    void hardAndEasyChangeEaseFactor() {
        CardState card = new CardState(CardStatus.REVIEW, days(3), 1, 2.5, 0);

        assertEquals(2.35, scheduler.next(card, Rating.HARD).easeFactor(), 0.001);
        assertEquals(2.5, scheduler.next(card, Rating.GOOD).easeFactor(), 0.001);
        assertEquals(2.65, scheduler.next(card, Rating.EASY).easeFactor(), 0.001);
    }

    @Test
    void forgottenCardStartsAgain() {
        CardState card = new CardState(CardStatus.REVIEW, days(20), 3, 2.5, 0);

        CardState result = scheduler.next(card, Rating.AGAIN);

        assertEquals(CardStatus.LEARNING, result.status());
        assertEquals(Intervals.DEFAULT.againMinutes(), result.intervalMinutes());
        assertEquals(0, result.repetitions());
        assertEquals(2.3, result.easeFactor(), 0.001);
        assertEquals(1, result.lapses());
        // после ошибки снова базовые интервалы
        assertEquals(days(3), scheduler.next(result, Rating.GOOD).intervalMinutes());
    }

    @Test
    void mistakeOnNewCardDoesNotLowerEase() {
        CardState result = scheduler.next(newCard(), Rating.AGAIN);

        assertEquals(Card.DEFAULT_EASE, result.easeFactor(), 0.001);
        assertEquals(0, result.lapses());
    }

    @Test
    void easeFactorHasLowerLimit() {
        CardState card = new CardState(CardStatus.REVIEW, days(5), 2, 1.4, 0);
        for (int i = 0; i < 10; i++) {
            card = scheduler.next(card, Rating.HARD);
        }
        assertEquals(Sm2Scheduler.MIN_EASE, card.easeFactor(), 0.001);
    }

    @Test
    void intervalHasUpperLimit() {
        CardState card = new CardState(CardStatus.LEARNED, days(300), 8, 2.8, 0);

        assertEquals(days(Sm2Scheduler.MAX_INTERVAL_DAYS), scheduler.next(card, Rating.EASY).intervalMinutes());
    }

    @Test
    void cardIsLearnedAfterThreeWeeks() {
        CardState card = new CardState(CardStatus.REVIEW, days(10), 2, 2.5, 0);

        CardState result = scheduler.next(card, Rating.GOOD);

        assertEquals(days(25), result.intervalMinutes());
        assertEquals(CardStatus.LEARNED, result.status());
    }

    @Test
    void userCanChangeFirstIntervals() {
        Intervals custom = new Intervals(5, 2, 4, 10);

        assertEquals(5, scheduler.next(newCard(), Rating.AGAIN, custom).intervalMinutes());
        assertEquals(days(2), scheduler.next(newCard(), Rating.HARD, custom).intervalMinutes());
        assertEquals(days(4), scheduler.next(newCard(), Rating.GOOD, custom).intervalMinutes());
        assertEquals(days(10), scheduler.next(newCard(), Rating.EASY, custom).intervalMinutes());

        // дальше интервал растёт от выбранного значения
        CardState afterGood = scheduler.next(newCard(), Rating.GOOD, custom);
        assertEquals(days(10), scheduler.next(afterGood, Rating.GOOD, custom).intervalMinutes());
    }

    @Test
    void previewShowsIntervalForEveryButton() {
        Map<Rating, Integer> preview = scheduler.preview(newCard(), Intervals.DEFAULT);

        assertEquals(Map.of(
                Rating.AGAIN, 10,
                Rating.HARD, days(1),
                Rating.GOOD, days(3),
                Rating.EASY, days(7)), preview);
    }

    private static CardState newCard() {
        return new CardState(CardStatus.NEW, 0, 0, Card.DEFAULT_EASE, 0);
    }

    private static int days(int n) {
        return n * Sm2Scheduler.MINUTES_PER_DAY;
    }
}
