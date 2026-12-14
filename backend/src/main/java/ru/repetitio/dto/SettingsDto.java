package ru.repetitio.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import ru.repetitio.model.CardDirection;
import ru.repetitio.model.UserSettings;

import java.time.LocalTime;

public record SettingsDto(
        boolean notificationsEnabled,

        @NotNull(message = "Укажите время напоминания")
        @JsonFormat(pattern = "HH:mm")
        LocalTime notificationTime,

        @NotBlank(message = "Укажите часовой пояс")
        String timezone,

        boolean intervalReminders,

        @NotNull(message = "Укажите начало тихого режима")
        @JsonFormat(pattern = "HH:mm")
        LocalTime quietFrom,

        @NotNull(message = "Укажите конец тихого режима")
        @JsonFormat(pattern = "HH:mm")
        LocalTime quietTo,

        @Min(value = 0, message = "Значение не может быть отрицательным")
        @Max(value = 200, message = "Не больше 200 новых карточек в день")
        int newCardsPerDay,

        @NotNull(message = "Выберите порядок показа карточек")
        CardDirection cardDirection,

        boolean autoSpeak,

        @Min(value = 1, message = "Не меньше 1 минуты")
        @Max(value = 1440, message = "Не больше 1440 минут (суток)")
        int againMinutes,

        @Min(value = 1, message = "Не меньше 1 дня")
        @Max(value = 365, message = "Не больше 365 дней")
        int hardDays,

        @Min(value = 1, message = "Не меньше 1 дня")
        @Max(value = 365, message = "Не больше 365 дней")
        int goodDays,

        @Min(value = 1, message = "Не меньше 1 дня")
        @Max(value = 365, message = "Не больше 365 дней")
        int easyDays
) {

    public static SettingsDto from(UserSettings s) {
        return new SettingsDto(s.isNotificationsEnabled(), s.getNotificationTime(), s.getTimezone(),
                s.isIntervalReminders(), s.getQuietFrom(), s.getQuietTo(), s.getNewCardsPerDay(),
                s.getCardDirection(), s.isAutoSpeak(), s.getAgainMinutes(), s.getHardDays(), s.getGoodDays(),
                s.getEasyDays());
    }
}
