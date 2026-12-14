package ru.repetitio.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.repetitio.dto.DeckDto;
import ru.repetitio.dto.DictionaryDetailsDto;
import ru.repetitio.dto.DictionarySetDto;
import ru.repetitio.dto.DictionaryWordDto;
import ru.repetitio.dto.ImportResultDto;
import ru.repetitio.exception.ApiException;
import ru.repetitio.model.Card;
import ru.repetitio.model.Deck;
import ru.repetitio.model.DictionarySet;
import ru.repetitio.model.DictionaryWord;
import ru.repetitio.model.User;
import ru.repetitio.repository.CardRepository;
import ru.repetitio.repository.DeckRepository;
import ru.repetitio.repository.DictionarySetRepository;
import ru.repetitio.repository.DictionaryWordRepository;
import ru.repetitio.repository.IdCount;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DictionaryService {

    private final DictionarySetRepository setRepository;
    private final DictionaryWordRepository wordRepository;
    private final DeckRepository deckRepository;
    private final CardRepository cardRepository;
    private final UserService userService;

    @Transactional(readOnly = true)
    public List<DictionarySetDto> getSets(Long userId) {
        User user = userService.getUser(userId);
        Map<Long, Long> wordCounts = new HashMap<>();
        for (IdCount row : wordRepository.countBySet()) {
            wordCounts.put(row.getId(), row.getTotal());
        }
        Set<Long> added = addedSetIds(userId);

        return setRepository.findByLanguageAndNativeLanguageOrderById(user.getTargetLanguage(), user.getNativeLanguage())
                .stream()
                .map(set -> DictionarySetDto.from(set, wordCounts.getOrDefault(set.getId(), 0L), added.contains(set.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public DictionaryDetailsDto getSet(Long userId, Long setId) {
        DictionarySet set = findSet(setId);
        List<DictionaryWordDto> words = wordRepository.findBySetIdOrderById(setId).stream()
                .map(DictionaryWordDto::from)
                .toList();
        return new DictionaryDetailsDto(set.getId(), set.getLanguage(), set.getTitle(), set.getDescription(),
                set.getLevel(), addedSetIds(userId).contains(setId), words);
    }

    /**
     * Копирует слова словаря в карточки пользователя. Для словаря заводится свой набор.
     * Если слово у пользователя уже есть и лежит без набора, карточка переносится в набор словаря
     * вместе со своим прогрессом; если оно в другом наборе - пропускается.
     */
    @Transactional
    public ImportResultDto importSet(Long userId, Long setId) {
        User user = userService.getUser(userId);
        DictionarySet set = findSet(setId);
        String language = user.getTargetLanguage();
        if (!set.getLanguage().equals(language)) {
            throw ApiException.badRequest("Этот словарь для другого языка");
        }

        Deck deck = deckRepository.findFirstByUserIdAndSourceSetId(userId, setId).orElseGet(() -> {
            Deck created = new Deck();
            created.setUserId(userId);
            created.setTitle(set.getTitle());
            created.setDescription(set.getDescription());
            created.setLanguage(language);
            created.setSourceSetId(setId);
            created.setCreatedAt(Instant.now());
            return deckRepository.save(created);
        });

        Map<String, Card> existing = new HashMap<>();
        for (Card card : cardRepository.findByUserIdAndLanguageOrderByCreatedAtDescIdDesc(userId, language)) {
            existing.putIfAbsent(card.getWord().toLowerCase(Locale.ROOT), card);
        }

        List<Card> cards = new ArrayList<>();
        int moved = 0;
        int skipped = 0;
        for (DictionaryWord word : wordRepository.findBySetIdOrderById(setId)) {
            Card card = existing.get(word.getWord().toLowerCase(Locale.ROOT));
            if (card == null) {
                Card created = Card.create(userId, language, deck.getId(), word.getWord(), word.getTranslation(),
                        word.getTranscription(), word.getExample());
                cards.add(created);
                existing.put(word.getWord().toLowerCase(Locale.ROOT), created);
            } else if (card.getDeckId() == null) {
                card.setDeckId(deck.getId());
                if (card.getTranscription() == null) {
                    card.setTranscription(word.getTranscription());
                }
                moved++;
            } else {
                skipped++;
            }
        }
        cardRepository.saveAll(cards);

        long total = cardRepository.countByDeckId(deck.getId());
        return new ImportResultDto(DeckDto.from(deck, total, 0), cards.size(), moved, skipped);
    }

    private Set<Long> addedSetIds(Long userId) {
        return deckRepository.findByUserIdAndSourceSetIdIsNotNull(userId).stream()
                .map(Deck::getSourceSetId)
                .collect(Collectors.toSet());
    }

    private DictionarySet findSet(Long setId) {
        return setRepository.findById(setId).orElseThrow(() -> ApiException.notFound("Словарь не найден"));
    }
}
