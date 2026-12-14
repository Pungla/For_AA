package ru.repetitio.dto;

import ru.repetitio.model.Role;

import java.time.Instant;
import java.time.LocalDate;

public record AdminUserDto(Long id, String email, String name, String targetLanguage, Role role, Instant createdAt,
                           long cards, long devices, LocalDate lastActivity) {
}
