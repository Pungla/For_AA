package ru.repetitio.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record SyncRequest(
        @NotNull
        @Size(max = 1000, message = "Слишком много ответов за один раз")
        @Valid
        List<ReviewRequest> reviews
) {
}
