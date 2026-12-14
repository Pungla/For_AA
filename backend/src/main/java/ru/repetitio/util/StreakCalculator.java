package ru.repetitio.util;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Подсчёт серий - сколько дней подряд пользователь занимался.
 * На вход подаются дни с занятиями, отсортированные по возрастанию.
 */
public final class StreakCalculator {

    private StreakCalculator() {
    }

    public static int current(List<LocalDate> days, LocalDate today) {
        Set<LocalDate> set = new HashSet<>(days);
        // если сегодня ещё не занимались, серия не прервана - у пользователя есть время до конца дня
        LocalDate day = set.contains(today) ? today : today.minusDays(1);
        int streak = 0;
        while (set.contains(day)) {
            streak++;
            day = day.minusDays(1);
        }
        return streak;
    }

    public static int best(List<LocalDate> days) {
        int best = 0;
        int current = 0;
        LocalDate previous = null;
        for (LocalDate day : days) {
            if (previous != null && day.equals(previous.plusDays(1))) {
                current++;
            } else {
                current = 1;
            }
            best = Math.max(best, current);
            previous = day;
        }
        return best;
    }
}
