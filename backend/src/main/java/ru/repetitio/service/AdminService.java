package ru.repetitio.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.repetitio.dto.AdminDictionarySetDto;
import ru.repetitio.dto.AdminOverviewDto;
import ru.repetitio.dto.AdminUserDto;
import ru.repetitio.dto.DictionaryDetailsDto;
import ru.repetitio.dto.DictionarySetRequest;
import ru.repetitio.dto.DictionaryWordDto;
import ru.repetitio.dto.DictionaryWordRequest;
import ru.repetitio.exception.ApiException;
import ru.repetitio.model.DictionarySet;
import ru.repetitio.model.DictionaryWord;
import ru.repetitio.model.NotificationType;
import ru.repetitio.repository.CardRepository;
import ru.repetitio.repository.DailyActivityRepository;
import ru.repetitio.repository.DictionarySetRepository;
import ru.repetitio.repository.DictionaryWordRepository;
import ru.repetitio.repository.IdCount;
import ru.repetitio.repository.NotificationLogRepository;
import ru.repetitio.repository.PushSubscriptionRepository;
import ru.repetitio.repository.ReviewRepository;
import ru.repetitio.repository.UserRepository;
import ru.repetitio.util.TextUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Функции администратора: сводка по работе приложения, список пользователей
 * и редактирование встроенных словарей.
 */
@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;
    private final CardRepository cardRepository;
    private final ReviewRepository reviewRepository;
    private final DailyActivityRepository activityRepository;
    private final PushSubscriptionRepository subscriptionRepository;
    private final NotificationLogRepository logRepository;
    private final DictionarySetRepository setRepository;
    private final DictionaryWordRepository wordRepository;

    @Transactional(readOnly = true)
    public AdminOverviewDto getOverview() {
        Instant now = Instant.now();
        Instant weekAgo = now.minus(7, ChronoUnit.DAYS);
        Instant startOfDay = LocalDate.now(ZoneId.systemDefault()).atStartOfDay(ZoneId.systemDefault()).toInstant();

        return new AdminOverviewDto(
                userRepository.count(),
                activityRepository.countActiveUsersSince(LocalDate.now().minusDays(6)),
                cardRepository.count(),
                reviewRepository.countByReviewedAtGreaterThanEqual(startOfDay),
                reviewRepository.countByReviewedAtGreaterThanEqual(weekAgo),
                subscriptionRepository.countByActiveTrue(),
                logRepository.countBySentAtGreaterThanEqualAndTypeNot(weekAgo, NotificationType.TEST),
                logRepository.countBySentAtGreaterThanEqualAndTypeNotAndDeliveredGreaterThan(weekAgo, NotificationType.TEST, 0),
                setRepository.count(),
                wordRepository.count());
    }

    @Transactional(readOnly = true)
    public List<AdminUserDto> getUsers() {
        Map<Long, Long> cards = toMap(cardRepository.countByUser());
        return userRepository.findAll().stream()
                .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                .map(user -> new AdminUserDto(user.getId(), user.getEmail(), user.getName(), user.getTargetLanguage(),
                        user.getRole(), user.getCreatedAt(), cards.getOrDefault(user.getId(), 0L),
                        subscriptionRepository.countByUserIdAndActiveTrue(user.getId()),
                        activityRepository.findLastActiveDay(user.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AdminDictionarySetDto> getDictionaries() {
        Map<Long, Long> words = toMap(wordRepository.countBySet());
        return setRepository.findAllByOrderByLanguageAscIdAsc().stream()
                .map(set -> AdminDictionarySetDto.from(set, words.getOrDefault(set.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public DictionaryDetailsDto getDictionary(Long setId) {
        DictionarySet set = findSet(setId);
        List<DictionaryWordDto> words = wordRepository.findBySetIdOrderById(setId).stream()
                .map(DictionaryWordDto::from)
                .toList();
        return new DictionaryDetailsDto(set.getId(), set.getLanguage(), set.getTitle(), set.getDescription(),
                set.getLevel(), false, words);
    }

    @Transactional
    public AdminDictionarySetDto createDictionary(DictionarySetRequest request) {
        DictionarySet set = new DictionarySet();
        fill(set, request);
        return AdminDictionarySetDto.from(setRepository.save(set), 0);
    }

    @Transactional
    public AdminDictionarySetDto updateDictionary(Long setId, DictionarySetRequest request) {
        DictionarySet set = findSet(setId);
        fill(set, request);
        return AdminDictionarySetDto.from(set, wordRepository.countBySetId(setId));
    }

    // слова словаря удаляются каскадно, карточки, которые пользователи уже добавили себе, остаются
    @Transactional
    public void deleteDictionary(Long setId) {
        setRepository.delete(findSet(setId));
    }

    @Transactional
    public DictionaryWordDto addWord(Long setId, DictionaryWordRequest request) {
        findSet(setId);
        DictionaryWord word = new DictionaryWord();
        word.setSetId(setId);
        fill(word, request);
        return DictionaryWordDto.from(wordRepository.save(word));
    }

    @Transactional
    public DictionaryWordDto updateWord(Long wordId, DictionaryWordRequest request) {
        DictionaryWord word = findWord(wordId);
        fill(word, request);
        return DictionaryWordDto.from(word);
    }

    @Transactional
    public void deleteWord(Long wordId) {
        wordRepository.delete(findWord(wordId));
    }

    private void fill(DictionarySet set, DictionarySetRequest request) {
        String language = UserService.languageCode(request.language());
        String nativeLanguage = UserService.languageCode(request.nativeLanguage());
        UserService.checkLanguagePair(nativeLanguage, language);
        set.setLanguage(language);
        set.setNativeLanguage(nativeLanguage);
        set.setTitle(request.title().trim());
        set.setDescription(TextUtils.trimToNull(request.description()));
        set.setLevel(TextUtils.trimToNull(request.level()));
    }

    private static void fill(DictionaryWord word, DictionaryWordRequest request) {
        word.setWord(request.word().trim());
        word.setTranslation(request.translation().trim());
        word.setTranscription(TextUtils.trimToNull(request.transcription()));
        word.setExample(TextUtils.trimToNull(request.example()));
    }

    private DictionarySet findSet(Long setId) {
        return setRepository.findById(setId).orElseThrow(() -> ApiException.notFound("Словарь не найден"));
    }

    private DictionaryWord findWord(Long wordId) {
        return wordRepository.findById(wordId).orElseThrow(() -> ApiException.notFound("Слово не найдено"));
    }

    private static Map<Long, Long> toMap(List<IdCount> rows) {
        Map<Long, Long> result = new HashMap<>();
        for (IdCount row : rows) {
            result.put(row.getId(), row.getTotal());
        }
        return result;
    }
}
