package ru.repetitio.model;

public enum NotificationType {
    // ежедневное напоминание в выбранное время
    DAILY,
    // у карточек наступил срок повторения
    INTERVAL,
    // пользователь пропустил несколько дней
    MISSED,
    // проверка из настроек
    TEST
}
