package ru.repetitio.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Совпадает по формату с PushSubscription.toJSON() из браузера.
 */
public record SubscriptionRequest(
        @NotBlank
        @Size(max = 1000)
        String endpoint,

        @NotNull
        @Valid
        Keys keys
) {

    public record Keys(@NotBlank String p256dh, @NotBlank String auth) {
    }
}
