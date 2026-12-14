package ru.repetitio.dto;

import java.util.List;

public record StatsDto(
        long totalCards,
        long newCards,
        long learningCards,
        long reviewCards,
        long learnedCards,
        long dueNow,
        long totalReviews,
        long successfulReviews,
        int currentStreak,
        int bestStreak,
        int studyDays,
        List<DayActivityDto> activity,
        List<ForecastDayDto> forecast
) {
}
