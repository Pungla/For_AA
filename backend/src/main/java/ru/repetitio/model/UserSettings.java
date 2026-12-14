package ru.repetitio.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.DateTimeException;
import java.time.LocalTime;
import java.time.ZoneId;

@Entity
@Table(name = "user_settings")
@Getter
@Setter
@NoArgsConstructor
public class UserSettings {

    public static final String DEFAULT_TIMEZONE = "Europe/Moscow";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;

    private boolean notificationsEnabled;

    // время ежедневного напоминания (по часовому поясу пользователя)
    private LocalTime notificationTime = LocalTime.of(19, 0);

    private String timezone = DEFAULT_TIMEZONE;

    // напоминать в течение дня, когда у карточек наступает срок повторения
    private boolean intervalReminders = true;

    // "не беспокоить" для интервальных напоминаний
    private LocalTime quietFrom = LocalTime.of(23, 0);
    private LocalTime quietTo = LocalTime.of(8, 0);

    private int newCardsPerDay = 20;

    // интервалы первого повторения для кнопок «Не помню», «Сложно», «Хорошо», «Легко»
    private int againMinutes = 10;
    private int hardDays = 1;
    private int goodDays = 3;
    private int easyDays = 7;

    @Enumerated(EnumType.STRING)
    private CardDirection cardDirection = CardDirection.FOREIGN_FIRST;

    private boolean autoSpeak;

    public UserSettings(Long userId) {
        this.userId = userId;
    }

    public ZoneId zone() {
        try {
            return ZoneId.of(timezone);
        } catch (DateTimeException e) {
            return ZoneId.of(DEFAULT_TIMEZONE);
        }
    }
}
