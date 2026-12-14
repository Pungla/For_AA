package ru.repetitio.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import nl.martijndwars.webpush.Encoding;
import nl.martijndwars.webpush.Notification;
import nl.martijndwars.webpush.PushService;
import org.apache.http.HttpResponse;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.repetitio.config.AppProperties;
import ru.repetitio.dto.PushMessage;
import ru.repetitio.dto.SubscriptionRequest;
import ru.repetitio.model.PushSubscription;
import ru.repetitio.repository.PushSubscriptionRepository;
import ru.repetitio.util.TextUtils;

import java.security.GeneralSecurityException;
import java.security.Security;
import java.time.Instant;
import java.util.List;

/**
 * Отправка сообщений через Web Push. Сообщение шифруется ключами подписки
 * (aes128gcm) и подписывается VAPID-ключом сервера, дальше его доставляет
 * push-сервис браузера (FCM у Chrome, Mozilla Push у Firefox, Apple у Safari).
 */
@Slf4j
@Service
public class WebPushService {

    // сколько push-сервис хранит сообщение, если устройство не в сети
    private static final int TTL_SECONDS = 12 * 60 * 60;

    private final PushSubscriptionRepository subscriptionRepository;
    private final ObjectMapper objectMapper;
    private final AppProperties.Push config;

    private PushService pushService;

    public WebPushService(PushSubscriptionRepository subscriptionRepository, ObjectMapper objectMapper,
                          AppProperties properties) {
        this.subscriptionRepository = subscriptionRepository;
        this.objectMapper = objectMapper;
        this.config = properties.push();
    }

    @PostConstruct
    void init() throws GeneralSecurityException {
        // библиотека работает с ключами через BouncyCastle
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
        pushService = new PushService(config.publicKey(), config.privateKey(), config.subject());
    }

    public String getPublicKey() {
        return config.publicKey();
    }

    public long countDevices(Long userId) {
        return subscriptionRepository.countByUserIdAndActiveTrue(userId);
    }

    @Transactional
    public void subscribe(Long userId, SubscriptionRequest request, String userAgent) {
        PushSubscription subscription = subscriptionRepository.findByEndpoint(request.endpoint())
                .orElseGet(PushSubscription::new);
        if (subscription.getId() == null) {
            subscription.setCreatedAt(Instant.now());
        }
        // на этом устройстве мог быть залогинен другой пользователь - подписка переходит к текущему
        subscription.setUserId(userId);
        subscription.setEndpoint(request.endpoint());
        subscription.setP256dh(request.keys().p256dh());
        subscription.setAuth(request.keys().auth());
        subscription.setUserAgent(TextUtils.truncate(userAgent, 300));
        subscription.setActive(true);
        subscriptionRepository.save(subscription);
    }

    @Transactional
    public void unsubscribe(Long userId, String endpoint) {
        subscriptionRepository.findByEndpoint(endpoint)
                .filter(s -> s.getUserId().equals(userId))
                .ifPresent(subscriptionRepository::delete);
    }

    /**
     * Отправляет сообщение на все активные устройства пользователя.
     *
     * @return на сколько устройств сообщение принято push-сервисом
     */
    public int send(Long userId, PushMessage message) {
        List<PushSubscription> subscriptions = subscriptionRepository.findByUserIdAndActiveTrue(userId);
        if (subscriptions.isEmpty()) {
            return 0;
        }
        byte[] payload = toJson(message);
        int delivered = 0;
        for (PushSubscription subscription : subscriptions) {
            if (sendTo(subscription, payload)) {
                delivered++;
            }
        }
        return delivered;
    }

    private boolean sendTo(PushSubscription subscription, byte[] payload) {
        try {
            Notification notification = new Notification(subscription.getEndpoint(), subscription.getP256dh(),
                    subscription.getAuth(), payload, TTL_SECONDS);
            HttpResponse response = pushService.send(notification, Encoding.AES128GCM);
            int status = response.getStatusLine().getStatusCode();
            if (status >= 200 && status < 300) {
                return true;
            }
            if (status == 404 || status == 410) {
                // подписка больше не действует: пользователь отозвал разрешение или очистил данные браузера
                subscription.setActive(false);
                subscriptionRepository.save(subscription);
                log.info("Push subscription {} is expired, disabled", subscription.getId());
            } else {
                log.warn("Push service returned {} for subscription {}", status, subscription.getId());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            log.warn("Failed to send push to subscription {}: {}", subscription.getId(), e.getMessage());
        }
        return false;
    }

    private byte[] toJson(PushMessage message) {
        try {
            return objectMapper.writeValueAsBytes(message);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
