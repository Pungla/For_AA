package ru.repetitio.service;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import ru.repetitio.ApiTestBase;
import ru.repetitio.model.Card;
import ru.repetitio.model.CardStatus;
import ru.repetitio.model.DailyActivity;
import ru.repetitio.model.NotificationLog;
import ru.repetitio.model.NotificationType;
import ru.repetitio.model.PushSubscription;
import ru.repetitio.model.User;
import ru.repetitio.model.UserSettings;
import ru.repetitio.repository.CardRepository;
import ru.repetitio.repository.DailyActivityRepository;
import ru.repetitio.repository.NotificationLogRepository;
import ru.repetitio.repository.PushSubscriptionRepository;
import ru.repetitio.repository.UserRepository;
import ru.repetitio.repository.UserSettingsRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Проверка расписания напоминаний. Время передаётся в ReminderService явно,
 * поэтому можно проверить любой момент суток, не дожидаясь его.
 */
class ReminderServiceTest extends ApiTestBase {

    // 19:05 по Москве
    private static final Instant EVENING = Instant.parse("2026-03-10T16:05:00Z");
    // 14:00 по Москве
    private static final Instant AFTERNOON = Instant.parse("2026-03-10T11:00:00Z");

    private static FakePushServer pushServer;

    @Autowired
    private ReminderService reminderService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private UserSettingsRepository settingsRepository;
    @Autowired
    private CardRepository cardRepository;
    @Autowired
    private PushSubscriptionRepository subscriptionRepository;
    @Autowired
    private NotificationLogRepository logRepository;
    @Autowired
    private DailyActivityRepository activityRepository;

    @BeforeAll
    static void startPushServer() throws Exception {
        pushServer = FakePushServer.start();
    }

    @AfterAll
    static void stopPushServer() {
        pushServer.stop();
    }

    @BeforeEach
    void resetPushServer() {
        pushServer.reset(201);
    }

    @Test
    void dailyReminderAtChosenTime() throws Exception {
        User user = createUser();
        UserSettings settings = createSettings(user, LocalTime.of(19, 0));
        createCard(user, "luggage", CardStatus.REVIEW, EVENING.minus(1, ChronoUnit.HOURS));
        createCard(user, "arrival", CardStatus.REVIEW, EVENING.plus(2, ChronoUnit.HOURS));
        subscribe(user);

        reminderService.process(settings, EVENING);

        List<NotificationLog> log = logRepository.findByUserIdOrderBySentAtDesc(user.getId());
        assertEquals(1, log.size());
        assertEquals(NotificationType.DAILY, log.get(0).getType());
        assertEquals("Сегодня вас ждут 2 карточки для изучения английского языка.", log.get(0).getBody());
        assertEquals(1, log.get(0).getDelivered());

        // сообщение действительно ушло на push-сервис, зашифрованное и с VAPID-подписью
        assertEquals(1, pushServer.requests().size());
        FakePushServer.Request request = pushServer.requests().get(0);
        assertEquals("aes128gcm", request.header("Content-Encoding"));
        assertTrue(request.header("Authorization").startsWith("vapid t="));
        assertTrue(request.body().length > 0);

        // через 10 минут не приходит ни второе ежедневное, ни отдельное о той же карточке
        reminderService.process(settings, EVENING.plus(10, ChronoUnit.MINUTES));
        assertEquals(1, logRepository.findByUserIdOrderBySentAtDesc(user.getId()).size());
    }

    @Test
    void noDailyReminderBeforeChosenTime() throws Exception {
        User user = createUser();
        UserSettings settings = createSettings(user, LocalTime.of(20, 0));
        createCard(user, "luggage", CardStatus.REVIEW, EVENING.minus(1, ChronoUnit.HOURS));
        subscribe(user);
        settings.setIntervalReminders(false);

        reminderService.process(settings, EVENING);

        assertTrue(logRepository.findByUserIdOrderBySentAtDesc(user.getId()).isEmpty());
    }

    @Test
    void pushTenMinutesAfterForgottenWord() throws Exception {
        // ответил «Не помню» и закрыл приложение - через 10 минут должно прийти напоминание с этим словом
        User user = createUser();
        UserSettings settings = createSettings(user, LocalTime.of(9, 0));
        Card card = createCard(user, "luggage", CardStatus.LEARNING, AFTERNOON);
        card.setLastReviewAt(AFTERNOON.minus(10, ChronoUnit.MINUTES));
        cardRepository.save(card);
        subscribe(user);

        reminderService.process(settings, AFTERNOON);

        NotificationLog entry = logRepository.findByUserIdOrderBySentAtDesc(user.getId()).get(0);
        assertEquals(NotificationType.INTERVAL, entry.getType());
        assertEquals("Пора повторить 1 карточку", entry.getTitle());
        assertEquals("luggage", entry.getBody());
        assertEquals(1, pushServer.requests().size());
    }

    @Test
    void dueReminderListsWordsAndGroupsCardsDueSoon() throws Exception {
        User user = createUser();
        UserSettings settings = createSettings(user, LocalTime.of(9, 0));
        createCard(user, "luggage", CardStatus.REVIEW, AFTERNOON.minus(1, ChronoUnit.MINUTES));
        // после ошибки срок через 3 минуты - войдёт в то же уведомление
        createCard(user, "arrival", CardStatus.LEARNING, AFTERNOON.plus(3, ChronoUnit.MINUTES));
        // обычная карточка на повторении, срок через 3 минуты - подождёт следующего раза
        createCard(user, "customs", CardStatus.REVIEW, AFTERNOON.plus(3, ChronoUnit.MINUTES));
        subscribe(user);

        reminderService.process(settings, AFTERNOON);

        NotificationLog entry = logRepository.findByUserIdOrderBySentAtDesc(user.getId()).get(0);
        assertEquals("Пора повторить 2 карточки", entry.getTitle());
        assertEquals("luggage, arrival", entry.getBody());
    }

    @Test
    void longWordListIsShortened() {
        List<Card> cards = List.of("one", "two", "three", "four", "five").stream()
                .map(word -> Card.create(1L, "en", null, word, word, null, null))
                .toList();
        assertEquals("one, two, three и ещё 2", ReminderService.wordList(cards));
    }

    @Test
    void noReminderUntilCardIsDue() throws Exception {
        User user = createUser();
        UserSettings settings = createSettings(user, LocalTime.of(9, 0));
        createCard(user, "arrival", CardStatus.LEARNING, AFTERNOON.plus(3, ChronoUnit.MINUTES));
        subscribe(user);

        reminderService.process(settings, AFTERNOON);

        assertTrue(logRepository.findByUserIdOrderBySentAtDesc(user.getId()).isEmpty());
    }

    @Test
    void sameDueDateIsRemindedOnce() throws Exception {
        User user = createUser();
        UserSettings settings = createSettings(user, LocalTime.of(9, 0));
        Card card = createCard(user, "luggage", CardStatus.REVIEW, AFTERNOON.minus(1, ChronoUnit.MINUTES));
        subscribe(user);

        reminderService.process(settings, AFTERNOON);
        // через два часа карточку так и не повторили - второй раз о ней не напоминаем
        reminderService.process(settings, AFTERNOON.plus(2, ChronoUnit.HOURS));
        assertEquals(1, logRepository.findByUserIdOrderBySentAtDesc(user.getId()).size());

        // карточку повторили, у неё новый срок - о нём напомним снова
        Card reloaded = cardRepository.findById(card.getId()).orElseThrow();
        reloaded.setNextReviewAt(AFTERNOON.plus(3, ChronoUnit.HOURS));
        cardRepository.save(reloaded);
        reminderService.process(settings, AFTERNOON.plus(3, ChronoUnit.HOURS));
        assertEquals(2, logRepository.findByUserIdOrderBySentAtDesc(user.getId()).size());
    }

    @Test
    void dueRemindersAreNotTooFrequent() throws Exception {
        User user = createUser();
        UserSettings settings = createSettings(user, LocalTime.of(9, 0));
        createCard(user, "luggage", CardStatus.REVIEW, AFTERNOON.minus(1, ChronoUnit.MINUTES));
        createCard(user, "arrival", CardStatus.REVIEW, AFTERNOON.plus(15, ChronoUnit.MINUTES));
        subscribe(user);

        reminderService.process(settings, AFTERNOON);
        // срок второй карточки наступил через 15 минут, но с прошлого уведомления прошло меньше min-gap
        reminderService.process(settings, AFTERNOON.plus(16, ChronoUnit.MINUTES));
        assertEquals(1, logRepository.findByUserIdOrderBySentAtDesc(user.getId()).size());

        reminderService.process(settings, AFTERNOON.plus(31, ChronoUnit.MINUTES));
        List<NotificationLog> log = logRepository.findByUserIdOrderBySentAtDesc(user.getId());
        assertEquals(2, log.size());
        assertEquals("arrival", log.get(0).getBody());
    }

    @Test
    void noDueReminderAtNight() throws Exception {
        Instant night = Instant.parse("2026-03-10T22:30:00Z"); // 01:30 по Москве
        User user = createUser();
        UserSettings settings = createSettings(user, LocalTime.of(9, 0));
        createCard(user, "luggage", CardStatus.REVIEW, night.minus(10, ChronoUnit.MINUTES));
        subscribe(user);

        reminderService.process(settings, night);

        assertTrue(logRepository.findByUserIdOrderBySentAtDesc(user.getId()).isEmpty());
    }

    @Test
    void reminderAboutMissedDays() throws Exception {
        User user = createUser();
        UserSettings settings = createSettings(user, LocalTime.of(19, 0));
        createCard(user, "luggage", CardStatus.REVIEW, EVENING.minus(2, ChronoUnit.DAYS));
        DailyActivity activity = new DailyActivity(user.getId(), LocalDate.of(2026, 3, 7));
        activity.setReviews(12);
        activityRepository.save(activity);
        subscribe(user);

        reminderService.process(settings, EVENING);

        NotificationLog entry = logRepository.findByUserIdOrderBySentAtDesc(user.getId()).get(0);
        assertEquals(NotificationType.MISSED, entry.getType());
        assertEquals("Последнее занятие было 3 дня назад. Пора повторить 1 карточку, пока слова не забылись.",
                entry.getBody());
    }

    @Test
    void expiredSubscriptionIsDisabled() throws Exception {
        pushServer.reset(410);
        User user = createUser();
        PushSubscription subscription = subscribe(user);

        int delivered = reminderService.sendTest(user.getId());

        assertEquals(0, delivered);
        assertFalse(subscriptionRepository.findById(subscription.getId()).orElseThrow().isActive());
    }

    private User createUser() {
        User user = new User();
        user.setEmail(UUID.randomUUID() + "@test.local");
        user.setPasswordHash("-");
        user.setNativeLanguage("ru");
        user.setTargetLanguage("en");
        user.setCreatedAt(EVENING.minus(30, ChronoUnit.DAYS));
        return userRepository.save(user);
    }

    private UserSettings createSettings(User user, LocalTime dailyTime) {
        UserSettings settings = new UserSettings(user.getId());
        settings.setNotificationsEnabled(true);
        settings.setNotificationTime(dailyTime);
        settings.setTimezone("Europe/Moscow");
        return settingsRepository.save(settings);
    }

    private Card createCard(User user, String word, CardStatus status, Instant nextReviewAt) {
        Card card = Card.create(user.getId(), "en", null, word, "перевод", null, null);
        card.setStatus(status);
        card.setIntervalMinutes(status == CardStatus.LEARNING ? 10 : 24 * 60);
        card.setRepetitionCount(status == CardStatus.LEARNING ? 0 : 1);
        card.setNextReviewAt(nextReviewAt);
        card.setLastReviewAt(nextReviewAt.minus(1, ChronoUnit.DAYS));
        return cardRepository.save(card);
    }

    private PushSubscription subscribe(User user) throws Exception {
        PushSubscription subscription = new PushSubscription();
        subscription.setUserId(user.getId());
        subscription.setEndpoint(pushServer.endpoint());
        subscription.setP256dh(FakePushServer.browserPublicKey());
        subscription.setAuth(FakePushServer.authSecret());
        subscription.setCreatedAt(Instant.now());
        subscription.setActive(true);
        return subscriptionRepository.save(subscription);
    }
}
