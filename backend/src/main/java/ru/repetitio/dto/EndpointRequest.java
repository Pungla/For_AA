package ru.repetitio.dto;

import jakarta.validation.constraints.NotBlank;

public record EndpointRequest(@NotBlank String endpoint) {
}
