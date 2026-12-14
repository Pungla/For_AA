package ru.repetitio.dto;

import ru.repetitio.model.Role;
import ru.repetitio.model.User;

import java.time.Instant;

public record UserDto(Long id, String email, String name, String nativeLanguage, String targetLanguage, Role role,
                      Instant createdAt) {

    public static UserDto from(User user) {
        return new UserDto(user.getId(), user.getEmail(), user.getName(), user.getNativeLanguage(),
                user.getTargetLanguage(), user.getRole(), user.getCreatedAt());
    }
}
