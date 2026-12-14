package ru.repetitio.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.repetitio.config.AppProperties;
import ru.repetitio.dto.CardDto;
import ru.repetitio.dto.DayActivityDto;
import ru.repetitio.dto.ReviewRequest;
import ru.repetitio.dto.StudyCardDto;
import ru.repetitio.dto.StudyQueueDto;
import ru.repetitio.dto.SummaryDto;
import ru.repetitio.dto.SyncResultDto;
import ru.repetitio.exception.ApiException;
import ru.repetitio.model.Card;
import ru.repetitio.model.CardStatus;
import ru.repetitio.model.DailyActivity;
import ru.repetitio.model.Rating;
import ru.repetitio.model.Review;
import ru.repetitio.model.User;
import ru.repetitio.model.UserSettings;
import ru.repetitio.repository.CardRepository;
import ru.repetitio.repository.DailyActivityRepository;
import ru.repetitio.repository.ReviewRepository;
import ru.repetitio.srs.CardState;
import ru.repetitio.srs.Intervals;
import ru.repetitio.srs.Sm2Scheduler;
import ru.repetitio.util.StreakCalculator;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StudyService {

    // больше за одно занятие всё равно никто не повторит
    private static final int MAX_DUE_IN_QUEUE = 100;

    private final CardRepository cardRepository;
    private final ReviewRepository reviewRepository;
    private final DailyActivityRepository activityRepository;
    private final UserService userService;
    private final SettingsService settingsService;
    private final Sm2Scheduler scheduler;
    private final AppProperties properties;

    /**
     * Очередь на занятие: сначала карточки, которым пора на повторение,
     * потом новые - не больше дневного лимита из настроек.
     */
    @Transactional(readOnly = true)
    public StudyQueueDto getQueue(Long userId, Long deckId) {
        User user = userService.getUser(userId);
        UserSettings settings = settingsService.getEntity(userId);
        Intervals intervals = Intervals.of(settings);
        Instant now = Instant.now();
        String language = user.getTargetLanguage();

        List<Card> due = cardRepository.findDue(userId, language, deckId, now, learningUntil(now),
                PageRequest.of(0, MAX_DUE_IN_QUEUE));
        int newLimit = remainingNewCards(userId, settings, now);
        List<Card> fresh = newLimit > 0
                ? cardRepository.findNew(userId, language, deckId, PageRequest.of(0, newLimit))
                : List.of();

        List<StudyCardDto> cards = new ArrayList<>(due.size() + fresh.size());
        due.forEach(card -> cards.add(toStudyCard(card, intervals)));
        fresh.forEach(card -> cards.add(toStudyCard(card, intervals)));
        return new StudyQueueDto(due.size(), fresh.size(), cards);
    }

    @Transactional
    public CardDto review(Long userId, ReviewRequest request) {
        Card card = cardRepository.findByIdAndUserId(request.cardId(), userId)
                .orElseThrow(() -> ApiException.notFound("Карточка не найдена"));
        UserSettings settings = settingsService.getEntity(userId);
        applyReview(card, request.rating(), reviewTime(request, Instant.now()), settings);
        return CardDto.from(card);
    }

    /**
     * Ответы, которые пользователь дал без интернета. Применяются по порядку времени.
     */
    @Transactional
    public SyncResultDto sync(Long userId, List<ReviewRequest> reviews) {
        UserSettings settings = settingsService.getEntity(userId);
        Instant now = Instant.now();
        List<ReviewRequest> sorted = reviews.stream()
                .sorted(Comparator.comparing(r -> reviewTime(r, now)))
                .toList();

        int applied = 0;
        int skipped = 0;
        for (ReviewRequest request : sorted) {
            Optional<Card> card = cardRepository.findByIdAndUserId(request.cardId(), userId);
            Instant reviewedAt = reviewTime(request, now);
            // карточку могли удалить или уже повторить позже, например с другого устройства
            if (card.isEmpty() || isOutdated(card.get(), reviewedAt)) {
                skipped++;
                continue;
            }
            applyReview(card.get(), request.rating(), reviewedAt, settings);
            applied++;
        }
        return new SyncResultDto(applied, skipped);
    }

    @Transactional(readOnly = true)
    public SummaryDto getSummary(Long userId) {
        User user = userService.getUser(userId);
        UserSettings settings = settingsService.getEntity(userId);
        ZoneId zone = settings.zone();
        Instant now = Instant.now();
        LocalDate today = LocalDate.ofInstant(now, zone);
        String language = user.getTargetLanguage();

        long dueNow = cardRepository.countDueForStudy(userId, language, now, learningUntil(now));
        Instant endOfDay = today.plusDays(1).atStartOfDay(zone).toInstant();
        long dueToday = cardRepository.countDue(userId, language, endOfDay);
        long newTotal = cardRepository.countByUserIdAndLanguageAndStatus(userId, language, CardStatus.NEW);
        long newAvailable = Math.min(newTotal, remainingNewCards(userId, settings, now));

        LocalDate weekStart = today.minusDays(6);
        Map<LocalDate, DailyActivity> lastWeek = activityRepository
                .findByUserIdAndActivityDateGreaterThanEqualOrderByActivityDate(userId, weekStart).stream()
                .collect(Collectors.toMap(DailyActivity::getActivityDate, Function.identity()));
        List<DayActivityDto> week = new ArrayList<>();
        for (LocalDate day = weekStart; !day.isAfter(today); day = day.plusDays(1)) {
            DailyActivity activity = lastWeek.get(day);
            week.add(activity == null
                    ? new DayActivityDto(day, 0, 0)
                    : new DayActivityDto(day, activity.getReviews(), activity.getCorrect()));
        }
        int reviewedToday = week.get(week.size() - 1).reviews();
        int streak = StreakCalculator.current(activityRepository.findActiveDays(userId), today);

        return new SummaryDto(dueNow, dueToday, newAvailable, reviewedToday, streak,
                cardRepository.findNextReviewAfter(userId, language, now),
                cardRepository.countByUserIdAndLanguage(userId, language), week);
    }

    private void applyReview(Card card, Rating rating, Instant reviewedAt, UserSettings settings) {
        boolean wasNew = card.getStatus() == CardStatus.NEW;
        CardState next = scheduler.next(toState(card), rating, Intervals.of(settings));

        card.setStatus(next.status());
        card.setIntervalMinutes(next.intervalMinutes());
        card.setRepetitionCount(next.repetitions());
        card.setEaseFactor(next.easeFactor());
        card.setLapses(next.lapses());
        card.setLastReviewAt(reviewedAt);
        card.setNextReviewAt(reviewedAt.plus(next.intervalMinutes(), ChronoUnit.MINUTES));
        cardRepository.save(card);

        Review review = new Review();
        review.setCardId(card.getId());
        review.setUserId(card.getUserId());
        review.setRating(rating);
        review.setReviewedAt(reviewedAt);
        review.setNextReviewAt(card.getNextReviewAt());
        review.setIntervalMinutes(next.intervalMinutes());
        reviewRepository.save(review);

        // день считаем по часовому поясу пользователя, а не сервера
        LocalDate day = LocalDate.ofInstant(reviewedAt, settings.zone());
        DailyActivity activity = activityRepository.findByUserIdAndActivityDate(card.getUserId(), day)
                .orElseGet(() -> new DailyActivity(card.getUserId(), day));
        activity.setReviews(activity.getReviews() + 1);
        if (rating != Rating.AGAIN) {
            activity.setCorrect(activity.getCorrect() + 1);
        }
        if (wasNew) {
            activity.setNewCards(activity.getNewCards() + 1);
        }
        activityRepository.save(activity);
    }

    private Instant learningUntil(Instant now) {
        return now.plus(properties.study().learnAhead());
    }

    private int remainingNewCards(Long userId, UserSettings settings, Instant now) {
        LocalDate today = LocalDate.ofInstant(now, settings.zone());
        int learnedToday = activityRepository.findByUserIdAndActivityDate(userId, today)
                .map(DailyActivity::getNewCards)
                .orElse(0);
        return Math.max(0, settings.getNewCardsPerDay() - learnedToday);
    }

    private StudyCardDto toStudyCard(Card card, Intervals intervals) {
        Map<Rating, Integer> preview = scheduler.preview(toState(card), intervals);
        return new StudyCardDto(card.getId(), card.getWord(), card.getTranslation(), card.getTranscription(),
                card.getExample(), card.getDeckId(), card.getStatus(), card.getRepetitionCount(),
                card.getNextReviewAt(), preview);
    }

    private static CardState toState(Card card) {
        return new CardState(card.getStatus(), card.getIntervalMinutes(), card.getRepetitionCount(),
                card.getEaseFactor(), card.getLapses());
    }

    // время ответа из будущего (сбитые часы на телефоне) заменяем текущим
    private static Instant reviewTime(ReviewRequest request, Instant now) {
        Instant time = request.reviewedAt();
        return time == null || time.isAfter(now) ? now : time;
    }

    private static boolean isOutdated(Card card, Instant reviewedAt) {
        return card.getLastReviewAt() != null && !reviewedAt.isAfter(card.getLastReviewAt());
    }
}
