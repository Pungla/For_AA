package ru.repetitio.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Подписка браузера на push-уведомления (одно устройство пользователя).
 */
@Entity
@Table(name = "push_subscriptions")
@Getter
@Setter
@NoArgsConstructor
public class PushSubscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;

    // адрес push-сервиса браузера, на который отправляется сообщение
    private String endpoint;

    // открытый ключ браузера и секрет для шифрования содержимого
    private String p256dh;

    private String auth;

    private String userAgent;

    private Instant createdAt;

    @Column(name = "is_active")
    private boolean active;
}
