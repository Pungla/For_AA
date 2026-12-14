package ru.repetitio.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.repetitio.dto.DayActivityDto;
import ru.repetitio.dto.ForecastDayDto;
import ru.repetitio.dto.StatsDto;
import ru.repetitio.model.CardStatus;
import ru.repetitio.model.DailyActivity;
import ru.repetitio.model.Rating;
import ru.repetitio.model.User;
import ru.repetitio.repository.CardRepository;
import ru.repetitio.repository.DailyActivityRepository;
import ru.repetitio.repository.ReviewRepository;
import ru.repetitio.repository.StatusCount;
import ru.repetitio.util.StreakCalculator;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StatsService {

    private static final int ACTIVITY_DAYS = 30;
    private static final int FORECAST_DAYS = 7;

    private final CardRepository cardRepository;
    private final ReviewRepository reviewRepository;
    private final DailyActivityRepository activityRepository;
    private final UserService userService;
    private final SettingsService settingsService;

    @Transactional(readOnly = true)
    public StatsDto getStats(Long userId) {
        User user = userService.getUser(userId);
        ZoneId zone = settingsService.getEntity(userId).zone();
        Instant now = Instant.now();
        LocalDate today = LocalDate.ofInstant(now, zone);
        String language = user.getTargetLanguage();

        Map<CardStatus, Long> byStatus = new EnumMap<>(CardStatus.class);
        for (StatusCount row : cardRepository.countByStatus(userId, language)) {
            byStatus.put(row.getStatus(), row.getTotal());
        }
        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();

        List<LocalDate> activeDays = activityRepository.findActiveDays(userId);

        return new StatsDto(
                total,
                byStatus.getOrDefault(CardStatus.NEW, 0L),
                byStatus.getOrDefault(CardStatus.LEARNING, 0L),
                byStatus.getOrDefault(CardStatus.REVIEW, 0L),
                byStatus.getOrDefault(CardStatus.LEARNED, 0L),
                cardRepository.countDue(userId, language, now),
                reviewRepository.countByUserId(userId),
                reviewRepository.countByUserIdAndRatingNot(userId, Rating.AGAIN),
                StreakCalculator.current(activeDays, today),
                StreakCalculator.best(activeDays),
                activeDays.size(),
                activity(userId, today),
                forecast(userId, language, today, zone)
        );
    }

    private List<DayActivityDto> activity(Long userId, LocalDate today) {
        LocalDate from = today.minusDays(ACTIVITY_DAYS - 1);
        Map<LocalDate, DailyActivity> byDate = activityRepository
                .findByUserIdAndActivityDateGreaterThanEqualOrderByActivityDate(userId, from).stream()
                .collect(Collectors.toMap(DailyActivity::getActivityDate, Function.identity()));

        List<DayActivityDto> result = new ArrayList<>(ACTIVITY_DAYS);
        for (LocalDate day = from; !day.isAfter(today); day = day.plusDays(1)) {
            DailyActivity a = byDate.get(day);
            result.add(a == null ? new DayActivityDto(day, 0, 0) : new DayActivityDto(day, a.getReviews(), a.getCorrect()));
        }
        return result;
    }

    // сколько карточек придётся повторять в ближайшие дни
    private List<ForecastDayDto> forecast(Long userId, String language, LocalDate today, ZoneId zone) {
        Instant until = today.plusDays(FORECAST_DAYS).atStartOfDay(zone).toInstant();
        long[] counts = new long[FORECAST_DAYS];
        for (Instant time : cardRepository.findReviewTimesBefore(userId, language, until)) {
            long index = ChronoUnit.DAYS.between(today, LocalDate.ofInstant(time, zone));
            // просроченные карточки тоже нужно повторить сегодня
            counts[(int) Math.max(0, index)]++;
        }

        List<ForecastDayDto> result = new ArrayList<>(FORECAST_DAYS);
        for (int i = 0; i < FORECAST_DAYS; i++) {
            result.add(new ForecastDayDto(today.plusDays(i), counts[i]));
        }
        return result;
    }
}
