package ru.repetitio.dto;

import ru.repetitio.model.NotificationLog;
import ru.repetitio.model.NotificationType;

import java.time.Instant;

public record NotificationDto(NotificationType type, String title, String body, Instant sentAt, int delivered) {

    public static NotificationDto from(NotificationLog log) {
        return new NotificationDto(log.getType(), log.getTitle(), log.getBody(), log.getSentAt(), log.getDelivered());
    }
}
