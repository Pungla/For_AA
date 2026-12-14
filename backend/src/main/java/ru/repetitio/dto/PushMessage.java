package ru.repetitio.dto;

/**
 * То, что уходит в push-сообщении. Service worker на клиенте показывает
 * title и body, а по нажатию открывает url.
 */
public record PushMessage(String title, String body, String url, String tag) {
}
