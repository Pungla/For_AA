package ru.repetitio.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import ru.repetitio.config.AppProperties;
import ru.repetitio.model.UserSettings;
import ru.repetitio.repository.UserSettingsRepository;

import java.time.Instant;

/**
 * Фоновая задача. Service worker не может сам "проснуться" в нужное время,
 * поэтому расписание проверяет сервер и присылает push, когда пора.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReminderScheduler {

    private final UserSettingsRepository settingsRepository;
    private final ReminderService reminderService;
    private final AppProperties properties;

    @Scheduled(cron = "${app.reminders.cron}")
    public void checkReminders() {
        if (!properties.reminders().enabled()) {
            return;
        }
        Instant now = Instant.now();
        for (UserSettings settings : settingsRepository.findWithActiveSubscriptions()) {
            try {
                reminderService.process(settings, now);
            } catch (Exception e) {
                // ошибка у одного пользователя не должна мешать остальным
                log.error("Reminder check failed for user {}", settings.getUserId(), e);
            }
        }
    }
}
