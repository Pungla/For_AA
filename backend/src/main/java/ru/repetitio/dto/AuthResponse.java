package ru.repetitio.dto;

public record AuthResponse(String token, UserDto user) {
}
