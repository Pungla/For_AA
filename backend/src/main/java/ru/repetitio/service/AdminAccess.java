package ru.repetitio.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.repetitio.config.AppProperties;
import ru.repetitio.model.Role;
import ru.repetitio.repository.UserRepository;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Администраторы задаются списком email в настройке app.admin-emails (переменная ADMIN_EMAILS).
 * Отдельной формы назначения нет: человек регистрируется как обычно и получает права,
 * если его адрес есть в списке.
 */
@Slf4j
@Component
public class AdminAccess {

    private final Set<String> adminEmails;
    private final UserRepository userRepository;

    public AdminAccess(AppProperties properties, UserRepository userRepository) {
        List<String> emails = properties.adminEmails() == null ? List.of() : properties.adminEmails();
        this.adminEmails = emails.stream()
                .map(email -> email.trim().toLowerCase(Locale.ROOT))
                .filter(email -> !email.isEmpty())
                .collect(Collectors.toSet());
        this.userRepository = userRepository;
    }

    public boolean isAdminEmail(String email) {
        return email != null && adminEmails.contains(email.toLowerCase(Locale.ROOT));
    }

    // адрес могли добавить в список уже после регистрации пользователя
    @Transactional
    @EventListener(ApplicationReadyEvent.class)
    public void promoteConfiguredAdmins() {
        for (String email : adminEmails) {
            userRepository.findByEmail(email)
                    .filter(user -> user.getRole() != Role.ADMIN)
                    .ifPresent(user -> {
                        user.setRole(Role.ADMIN);
                        log.info("User {} got admin rights from app.admin-emails", email);
                    });
        }
    }
}
