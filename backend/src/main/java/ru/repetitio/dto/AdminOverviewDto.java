package ru.repetitio.dto;

/**
 * Сводка для администратора: сколько людей пользуются приложением
 * и доходят ли до них уведомления.
 */
public record AdminOverviewDto(
        long users,
        long activeUsersWeek,
        long cards,
        long reviewsToday,
        long reviewsWeek,
        long activeSubscriptions,
        long notificationsWeek,
        long notificationsDeliveredWeek,
        long dictionarySets,
        long dictionaryWords
) {
}
