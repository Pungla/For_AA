package ru.repetitio.dto;

import java.time.Instant;
import java.util.List;

/**
 * Данные для главной страницы.
 */
public record SummaryDto(long dueNow, long dueToday, long newAvailable, int reviewedToday, int streak,
                         Instant nextReviewAt, long totalCards, List<DayActivityDto> week) {
}
