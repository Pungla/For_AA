package ru.repetitio.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.repetitio.dto.AuthResponse;
import ru.repetitio.dto.LoginRequest;
import ru.repetitio.dto.RegisterRequest;
import ru.repetitio.dto.UserDto;
import ru.repetitio.exception.ApiException;
import ru.repetitio.model.Role;
import ru.repetitio.model.User;
import ru.repetitio.model.UserSettings;
import ru.repetitio.repository.UserRepository;
import ru.repetitio.repository.UserSettingsRepository;
import ru.repetitio.security.JwtService;
import ru.repetitio.util.TextUtils;

import java.time.Instant;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final UserSettingsRepository settingsRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AdminAccess adminAccess;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Пользователь с таким email уже зарегистрирован");
        }

        String nativeLanguage = TextUtils.isBlank(request.nativeLanguage())
                ? "ru" : UserService.languageCode(request.nativeLanguage());
        String targetLanguage = TextUtils.isBlank(request.targetLanguage())
                ? "en" : UserService.languageCode(request.targetLanguage());
        UserService.checkLanguagePair(nativeLanguage, targetLanguage);

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setName(TextUtils.trimToNull(request.name()));
        user.setNativeLanguage(nativeLanguage);
        user.setTargetLanguage(targetLanguage);
        user.setRole(adminAccess.isAdminEmail(email) ? Role.ADMIN : Role.USER);
        user.setCreatedAt(Instant.now());
        userRepository.save(user);

        UserSettings settings = new UserSettings(user.getId());
        // часовой пояс приходит из браузера, без него напоминания придут не вовремя
        if (!TextUtils.isBlank(request.timezone())) {
            settings.setTimezone(SettingsService.checkTimezone(request.timezone()));
        }
        settingsRepository.save(settings);

        return new AuthResponse(jwtService.generateToken(user), UserDto.from(user));
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(normalizeEmail(request.email()))
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Неверный email или пароль"));
        if (!user.isAdmin() && adminAccess.isAdminEmail(user.getEmail())) {
            user.setRole(Role.ADMIN);
        }
        return new AuthResponse(jwtService.generateToken(user), UserDto.from(user));
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
