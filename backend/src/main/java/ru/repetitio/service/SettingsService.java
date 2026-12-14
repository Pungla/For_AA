package ru.repetitio.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.repetitio.dto.SettingsDto;
import ru.repetitio.exception.ApiException;
import ru.repetitio.model.UserSettings;
import ru.repetitio.repository.UserSettingsRepository;

import java.time.DateTimeException;
import java.time.ZoneId;

@Service
@RequiredArgsConstructor
public class SettingsService {

    private final UserSettingsRepository settingsRepository;

    /**
     * Настройки создаются при регистрации. Если записи всё же нет,
     * возвращаем значения по умолчанию, ничего не сохраняя.
     */
    public UserSettings getEntity(Long userId) {
        return settingsRepository.findByUserId(userId).orElseGet(() -> new UserSettings(userId));
    }

    @Transactional(readOnly = true)
    public SettingsDto get(Long userId) {
        return SettingsDto.from(getEntity(userId));
    }

    @Transactional
    public SettingsDto update(Long userId, SettingsDto request) {
        UserSettings settings = getEntity(userId);
        settings.setTimezone(checkTimezone(request.timezone()));
        settings.setNotificationsEnabled(request.notificationsEnabled());
        settings.setNotificationTime(request.notificationTime());
        settings.setIntervalReminders(request.intervalReminders());
        settings.setQuietFrom(request.quietFrom());
        settings.setQuietTo(request.quietTo());
        settings.setNewCardsPerDay(request.newCardsPerDay());
        settings.setCardDirection(request.cardDirection());
        settings.setAutoSpeak(request.autoSpeak());
        checkIntervals(request);
        settings.setAgainMinutes(request.againMinutes());
        settings.setHardDays(request.hardDays());
        settings.setGoodDays(request.goodDays());
        settings.setEasyDays(request.easyDays());
        return SettingsDto.from(settingsRepository.save(settings));
    }

    // иначе «Легко» могло бы откладывать слово на меньший срок, чем «Сложно»
    private static void checkIntervals(SettingsDto request) {
        if (request.hardDays() > request.goodDays() || request.goodDays() > request.easyDays()) {
            throw ApiException.badRequest("Интервалы должны идти по возрастанию: «Сложно» ≤ «Хорошо» ≤ «Легко»");
        }
    }

    static String checkTimezone(String timezone) {
        try {
            return ZoneId.of(timezone.trim()).getId();
        } catch (DateTimeException e) {
            throw ApiException.badRequest("Неизвестный часовой пояс: " + timezone);
        }
    }
}
