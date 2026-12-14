package ru.repetitio.security;

import ru.repetitio.model.Role;

/**
 * Данные пользователя из JWT, кладутся в SecurityContext как principal.
 */
public record AuthUser(Long id, String email, Role role) {
}
