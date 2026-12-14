package ru.repetitio.dto;

import java.util.List;

/**
 * Сколько устройств пользователя подписано на уведомления и что ему отправлялось последним.
 * Показывается в настройках, чтобы было видно, работают ли напоминания.
 */
public record PushStatusDto(long devices, List<NotificationDto> recent) {
}
