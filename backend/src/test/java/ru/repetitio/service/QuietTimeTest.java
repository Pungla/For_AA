package ru.repetitio.service;

import org.junit.jupiter.api.Test;

import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuietTimeTest {

    @Test
    void quietHoursOverMidnight() {
        LocalTime from = LocalTime.of(23, 0);
        LocalTime to = LocalTime.of(8, 0);

        assertTrue(ReminderService.isQuietTime(from, to, LocalTime.of(23, 0)));
        assertTrue(ReminderService.isQuietTime(from, to, LocalTime.of(2, 30)));
        assertTrue(ReminderService.isQuietTime(from, to, LocalTime.of(7, 59)));
        assertFalse(ReminderService.isQuietTime(from, to, LocalTime.of(8, 0)));
        assertFalse(ReminderService.isQuietTime(from, to, LocalTime.of(14, 0)));
    }

    @Test
    void quietHoursInsideOneDay() {
        LocalTime from = LocalTime.of(13, 0);
        LocalTime to = LocalTime.of(15, 0);

        assertTrue(ReminderService.isQuietTime(from, to, LocalTime.of(14, 0)));
        assertFalse(ReminderService.isQuietTime(from, to, LocalTime.of(15, 0)));
        assertFalse(ReminderService.isQuietTime(from, to, LocalTime.of(9, 0)));
    }

    @Test
    void sameStartAndEndMeansDisabled() {
        LocalTime time = LocalTime.of(22, 0);
        assertFalse(ReminderService.isQuietTime(time, time, LocalTime.of(22, 0)));
        assertFalse(ReminderService.isQuietTime(time, time, LocalTime.of(3, 0)));
    }
}
