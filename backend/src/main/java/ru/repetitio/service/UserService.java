package ru.repetitio.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.repetitio.dto.ProfileRequest;
import ru.repetitio.dto.UserDto;
import ru.repetitio.exception.ApiException;
import ru.repetitio.model.Language;
import ru.repetitio.model.User;
import ru.repetitio.repository.UserRepository;
import ru.repetitio.util.TextUtils;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    public User getUser(Long id) {
        // токен может пережить пользователя, поэтому 401, а не 404
        return userRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Пользователь не найден"));
    }

    @Transactional(readOnly = true)
    public UserDto getProfile(Long userId) {
        return UserDto.from(getUser(userId));
    }

    @Transactional
    public UserDto updateProfile(Long userId, ProfileRequest request) {
        User user = getUser(userId);
        String nativeLanguage = languageCode(request.nativeLanguage());
        String targetLanguage = languageCode(request.targetLanguage());
        checkLanguagePair(nativeLanguage, targetLanguage);

        user.setName(TextUtils.trimToNull(request.name()));
        user.setNativeLanguage(nativeLanguage);
        user.setTargetLanguage(targetLanguage);
        return UserDto.from(user);
    }

    static String languageCode(String code) {
        return Language.byCode(code)
                .map(Language::code)
                .orElseThrow(() -> ApiException.badRequest("Язык не поддерживается: " + code));
    }

    static void checkLanguagePair(String nativeLanguage, String targetLanguage) {
        if (nativeLanguage.equals(targetLanguage)) {
            throw ApiException.badRequest("Изучаемый язык должен отличаться от родного");
        }
    }
}
