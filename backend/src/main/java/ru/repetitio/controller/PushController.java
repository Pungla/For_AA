package ru.repetitio.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.repetitio.dto.EndpointRequest;
import ru.repetitio.dto.PushStatusDto;
import ru.repetitio.dto.SubscriptionRequest;
import ru.repetitio.security.AuthUser;
import ru.repetitio.service.ReminderService;
import ru.repetitio.service.WebPushService;

import java.util.Map;

@RestController
@RequestMapping("/api/push")
@RequiredArgsConstructor
public class PushController {

    private final WebPushService webPushService;
    private final ReminderService reminderService;

    // открытый VAPID-ключ нужен браузеру для pushManager.subscribe()
    @GetMapping("/key")
    public Map<String, String> getPublicKey() {
        return Map.of("publicKey", webPushService.getPublicKey());
    }

    @PostMapping("/subscribe")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void subscribe(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody SubscriptionRequest request,
                          @RequestHeader(value = "User-Agent", required = false) String userAgent) {
        webPushService.subscribe(user.id(), request, userAgent);
    }

    @PostMapping("/unsubscribe")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unsubscribe(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody EndpointRequest request) {
        webPushService.unsubscribe(user.id(), request.endpoint());
    }

    @PostMapping("/test")
    public Map<String, Integer> sendTest(@AuthenticationPrincipal AuthUser user) {
        return Map.of("delivered", reminderService.sendTest(user.id()));
    }

    // сколько устройств подписано и какие уведомления отправлялись последними
    @GetMapping("/status")
    public PushStatusDto getStatus(@AuthenticationPrincipal AuthUser user) {
        return new PushStatusDto(webPushService.countDevices(user.id()), reminderService.recentNotifications(user.id()));
    }
}
