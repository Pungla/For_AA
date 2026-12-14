package ru.repetitio.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.repetitio.dto.DeckDto;
import ru.repetitio.dto.DeckRequest;
import ru.repetitio.exception.ApiException;
import ru.repetitio.model.Deck;
import ru.repetitio.model.User;
import ru.repetitio.repository.CardRepository;
import ru.repetitio.repository.DeckRepository;
import ru.repetitio.repository.IdCount;
import ru.repetitio.util.TextUtils;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DeckService {

    private final DeckRepository deckRepository;
    private final CardRepository cardRepository;
    private final UserService userService;

    @Transactional(readOnly = true)
    public List<DeckDto> getDecks(Long userId) {
        User user = userService.getUser(userId);
        Map<Long, Long> cardCounts = toMap(cardRepository.countByDeck(userId));
        Map<Long, Long> dueCounts = toMap(cardRepository.countDueByDeck(userId, Instant.now()));
        return deckRepository.findByUserIdAndLanguageOrderByCreatedAtDescIdDesc(userId, user.getTargetLanguage())
                .stream()
                .map(deck -> DeckDto.from(deck,
                        cardCounts.getOrDefault(deck.getId(), 0L),
                        dueCounts.getOrDefault(deck.getId(), 0L)))
                .toList();
    }

    @Transactional
    public DeckDto create(Long userId, DeckRequest request) {
        User user = userService.getUser(userId);
        Deck deck = new Deck();
        deck.setUserId(userId);
        deck.setLanguage(user.getTargetLanguage());
        deck.setTitle(request.title().trim());
        deck.setDescription(TextUtils.trimToNull(request.description()));
        deck.setCreatedAt(Instant.now());
        return DeckDto.from(deckRepository.save(deck), 0, 0);
    }

    @Transactional
    public DeckDto update(Long userId, Long deckId, DeckRequest request) {
        Deck deck = getOwnDeck(userId, deckId);
        deck.setTitle(request.title().trim());
        deck.setDescription(TextUtils.trimToNull(request.description()));
        long cards = cardRepository.countByDeckId(deckId);
        long due = cardRepository.countDueInDeck(deckId, Instant.now());
        return DeckDto.from(deck, cards, due);
    }

    @Transactional
    public void delete(Long userId, Long deckId, boolean withCards) {
        Deck deck = getOwnDeck(userId, deckId);
        if (withCards) {
            cardRepository.deleteByDeck(userId, deckId);
        }
        // если карточки оставляем, их deck_id обнулит внешний ключ (on delete set null)
        deckRepository.delete(deck);
    }

    private Deck getOwnDeck(Long userId, Long deckId) {
        return deckRepository.findByIdAndUserId(deckId, userId)
                .orElseThrow(() -> ApiException.notFound("Набор не найден"));
    }

    private static Map<Long, Long> toMap(List<IdCount> rows) {
        Map<Long, Long> result = new HashMap<>();
        for (IdCount row : rows) {
            result.put(row.getId(), row.getTotal());
        }
        return result;
    }
}
