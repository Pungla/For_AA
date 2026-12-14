package ru.repetitio.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.repetitio.config.AppProperties;
import ru.repetitio.dto.NotificationDto;
import ru.repetitio.dto.PushMessage;
import ru.repetitio.model.Card;
import ru.repetitio.model.CardStatus;
import ru.repetitio.model.Language;
import ru.repetitio.model.NotificationLog;
import ru.repetitio.model.NotificationType;
import ru.repetitio.model.User;
import ru.repetitio.model.UserSettings;
import ru.repetitio.repository.CardRepository;
import ru.repetitio.repository.DailyActivityRepository;
import ru.repetitio.repository.NotificationLogRepository;
import ru.repetitio.repository.UserRepository;
import ru.repetitio.util.Plural;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Решает, какое напоминание и когда отправить пользователю.
 *
 * <ul>
 *     <li>Ежедневное - в выбранное пользователем время, если на сегодня есть карточки
 *     или пользователь пропустил несколько дней.</li>
 *     <li>О наступившем сроке - как только у карточек подходит время повторения
 *     (например, через 10 минут после ответа «Не помню»). В тексте перечисляются сами слова.
 *     О каждом сроке карточки напоминаем один раз, такие уведомления приходят не чаще min-gap
 *     и не приходят во время "тихих часов".</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReminderService {

    private static final String STUDY_URL = "/study";
    // сколько слов перечислять в тексте уведомления
    private static final int WORDS_IN_MESSAGE = 3;

    private final UserRepository userRepository;
    private final CardRepository cardRepository;
    private final DailyActivityRepository activityRepository;
    private final NotificationLogRepository logRepository;
    private final WebPushService webPushService;
    private final AppProperties properties;

    record Reminder(NotificationType type, PushMessage message, List<Long> cardIds) {
    }

    public void process(UserSettings settings, Instant now) {
        User user = userRepository.findById(settings.getUserId()).orElse(null);
        if (user == null) {
            return;
        }
        ZonedDateTime local = now.atZone(settings.zone());

        if (isDailyTime(settings, local) && !dailySentToday(user.getId(), local)) {
            Optional<Reminder> daily = dailyReminder(user, local);
            if (daily.isPresent()) {
                send(user.getId(), daily.get(), now);
                return;
            }
        }

        if (settings.isIntervalReminders()
                && !isQuietTime(settings.getQuietFrom(), settings.getQuietTo(), local.toLocalTime())) {
            dueReminder(user, now).ifPresent(reminder -> send(user.getId(), reminder, now));
        }
    }

    public int sendTest(Long userId) {
        PushMessage message = new PushMessage("Уведомления работают",
                "Так будут выглядеть напоминания о повторении слов.", "/", "test");
        return send(userId, new Reminder(NotificationType.TEST, message, List.of()), Instant.now());
    }

    public List<NotificationDto> recentNotifications(Long userId) {
        return logRepository.findTop5ByUserIdOrderBySentAtDesc(userId).stream()
                .map(NotificationDto::from)
                .toList();
    }

    Optional<Reminder> dailyReminder(User user, ZonedDateTime local) {
        LocalDate today = local.toLocalDate();
        ZoneId zone = local.getZone();
        String language = user.getTargetLanguage();
        Instant endOfDay = today.plusDays(1).atStartOfDay(zone).toInstant();
        long dueToday = cardRepository.countDue(user.getId(), language, endOfDay);
        // карточки, у которых срок уже наступил, ежедневное напоминание "закрывает":
        // отдельное уведомление о них через минуту было бы лишним
        List<Long> dueNow = notifyCandidates(user, local.toInstant()).stream().map(Card::getId).toList();

        LocalDate lastActive = activityRepository.findLastActiveDay(user.getId());
        boolean studiedToday = today.equals(lastActive);

        // больше суток без занятий - напоминание о пропущенных днях
        if (!studiedToday && lastActive != null && lastActive.isBefore(today.minusDays(1))) {
            long missedDays = ChronoUnit.DAYS.between(lastActive, today);
            String body = "Последнее занятие было " + Plural.days(missedDays) + " назад. "
                    + (dueToday > 0
                    ? "Пора повторить " + Plural.cardsAccusative(dueToday) + ", пока слова не забылись."
                    : "Загляните хотя бы на пару минут.");
            return Optional.of(new Reminder(NotificationType.MISSED,
                    new PushMessage("Вы давно не занимались", body, STUDY_URL, "daily"), dueNow));
        }

        if (dueToday > 0) {
            String body = "Сегодня " + Plural.choose(dueToday, "вас ждёт ", "вас ждут ", "вас ждут ")
                    + Plural.cards(dueToday) + " для изучения " + languageGenitive(language) + " языка.";
            return Optional.of(new Reminder(NotificationType.DAILY,
                    new PushMessage("Время повторить слова!", body, STUDY_URL, "daily"), dueNow));
        }

        if (!studiedToday && cardRepository.countByUserIdAndLanguageAndStatus(user.getId(), language, CardStatus.NEW) > 0) {
            return Optional.of(new Reminder(NotificationType.DAILY,
                    new PushMessage("Пора учить новые слова",
                            "Сегодня вы ещё не занимались. Выучите несколько новых слов!", STUDY_URL, "daily"),
                    List.of()));
        }
        return Optional.empty();
    }

    Optional<Reminder> dueReminder(User user, Instant now) {
        Instant lastSent = logRepository.findLastSentAt(user.getId(), NotificationType.INTERVAL);
        if (lastSent != null && lastSent.isAfter(now.minus(properties.reminders().minGap()))) {
            return Optional.empty();
        }

        List<Card> cards = notifyCandidates(user, now);
        // в список попадают и карточки, срок которых наступит через пару минут,
        // но отправляем только когда срок подошёл хотя бы у одной
        boolean anyDue = cards.stream().anyMatch(card -> !card.getNextReviewAt().isAfter(now));
        if (!anyDue) {
            return Optional.empty();
        }

        String title = "Пора повторить " + Plural.cardsAccusative(cards.size());
        List<Long> ids = cards.stream().map(Card::getId).toList();
        return Optional.of(new Reminder(NotificationType.INTERVAL,
                new PushMessage(title, wordList(cards), STUDY_URL, "interval"), ids));
    }

    private List<Card> notifyCandidates(User user, Instant now) {
        return cardRepository.findToNotify(user.getId(), user.getTargetLanguage(), now,
                now.plus(properties.study().learnAhead()));
    }

    // "luggage, arrival, customs и ещё 2"
    static String wordList(List<Card> cards) {
        String words = cards.stream()
                .limit(WORDS_IN_MESSAGE)
                .map(Card::getWord)
                .collect(Collectors.joining(", "));
        int rest = cards.size() - WORDS_IN_MESSAGE;
        return rest > 0 ? words + " и ещё " + rest : words;
    }

    private int send(Long userId, Reminder reminder, Instant now) {
        int delivered = webPushService.send(userId, reminder.message());
        if (!reminder.cardIds().isEmpty()) {
            cardRepository.markNotified(reminder.cardIds(), now);
        }

        NotificationLog entry = new NotificationLog();
        entry.setUserId(userId);
        entry.setType(reminder.type());
        entry.setTitle(reminder.message().title());
        entry.setBody(reminder.message().body());
        entry.setSentAt(now);
        entry.setDelivered(delivered);
        logRepository.save(entry);

        log.info("Reminder {} for user {} delivered to {} device(s)", reminder.type(), userId, delivered);
        return delivered;
    }

    private boolean isDailyTime(UserSettings settings, ZonedDateTime local) {
        ZonedDateTime planned = local.with(settings.getNotificationTime());
        return !local.isBefore(planned) && local.isBefore(planned.plus(properties.reminders().dailyWindow()));
    }

    private boolean dailySentToday(Long userId, ZonedDateTime local) {
        Instant startOfDay = local.toLocalDate().atStartOfDay(local.getZone()).toInstant();
        return logRepository.existsByUserIdAndTypeInAndSentAtGreaterThanEqual(userId,
                List.of(NotificationType.DAILY, NotificationType.MISSED), startOfDay);
    }

    /**
     * Тихие часы могут переходить через полночь (например, с 23:00 до 08:00).
     * Если начало и конец совпадают, тихий режим выключен.
     */
    static boolean isQuietTime(LocalTime from, LocalTime to, LocalTime time) {
        if (from.equals(to)) {
            return false;
        }
        if (from.isBefore(to)) {
            return !time.isBefore(from) && time.isBefore(to);
        }
        return !time.isBefore(from) || time.isBefore(to);
    }

    private static String languageGenitive(String code) {
        return Language.byCode(code).map(Language::getGenitive).orElse(code);
    }
}
