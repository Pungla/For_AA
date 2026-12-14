package ru.repetitio.util;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StreakCalculatorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 3, 10);

    @Test
    void noActivity() {
        assertEquals(0, StreakCalculator.current(List.of(), TODAY));
        assertEquals(0, StreakCalculator.best(List.of()));
    }

    @Test
    void streakIncludesToday() {
        List<LocalDate> days = List.of(day(8), day(9), day(10));
        assertEquals(3, StreakCalculator.current(days, TODAY));
    }

    @Test
    void streakIsKeptUntilTheEndOfTheDay() {
        // вчера занимались, сегодня ещё нет - серия пока не прервана
        List<LocalDate> days = List.of(day(7), day(8), day(9));
        assertEquals(3, StreakCalculator.current(days, TODAY));
    }

    @Test
    void streakIsBrokenAfterMissedDay() {
        List<LocalDate> days = List.of(day(6), day(7), day(8));
        assertEquals(0, StreakCalculator.current(days, TODAY));
    }

    @Test
    void bestStreak() {
        List<LocalDate> days = List.of(day(1), day(2), day(3), day(5), day(6), day(7), day(8), day(10));
        assertEquals(4, StreakCalculator.best(days));
    }

    private static LocalDate day(int dayOfMonth) {
        return LocalDate.of(2026, 3, dayOfMonth);
    }
}
