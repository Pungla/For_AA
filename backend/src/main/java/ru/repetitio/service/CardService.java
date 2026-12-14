package ru.repetitio.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.repetitio.dto.CardDto;
import ru.repetitio.dto.CardRequest;
import ru.repetitio.dto.ReviewHistoryDto;
import ru.repetitio.exception.ApiException;
import ru.repetitio.model.Card;
import ru.repetitio.model.Deck;
import ru.repetitio.model.User;
import ru.repetitio.repository.CardRepository;
import ru.repetitio.repository.DeckRepository;
import ru.repetitio.repository.ReviewRepository;
import ru.repetitio.util.TextUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CardService {

    private final CardRepository cardRepository;
    private final DeckRepository deckRepository;
    private final ReviewRepository reviewRepository;
    private final UserService userService;

    /**
     * Все карточки текущего изучаемого языка. Пагинации нет: список целиком
     * кэшируется service worker'ом и доступен без интернета.
     */
    @Transactional(readOnly = true)
    public List<CardDto> getCards(Long userId) {
        User user = userService.getUser(userId);
        return cardRepository.findByUserIdAndLanguageOrderByCreatedAtDescIdDesc(userId, user.getTargetLanguage())
                .stream()
                .map(CardDto::from)
                .toList();
    }

    @Transactional
    public CardDto create(Long userId, CardRequest request) {
        User user = userService.getUser(userId);
        Long deckId = checkDeck(userId, request.deckId(), user.getTargetLanguage());
        Card card = Card.create(userId, user.getTargetLanguage(), deckId, request.word().trim(),
                request.translation().trim(), TextUtils.trimToNull(request.transcription()),
                TextUtils.trimToNull(request.example()));
        return CardDto.from(cardRepository.save(card));
    }

    @Transactional
    public CardDto update(Long userId, Long cardId, CardRequest request) {
        Card card = getOwnCard(userId, cardId);
        card.setDeckId(checkDeck(userId, request.deckId(), card.getLanguage()));
        card.setWord(request.word().trim());
        card.setTranslation(request.translation().trim());
        card.setTranscription(TextUtils.trimToNull(request.transcription()));
        card.setExample(TextUtils.trimToNull(request.example()));
        return CardDto.from(card);
    }

    @Transactional
    public void delete(Long userId, Long cardId) {
        cardRepository.delete(getOwnCard(userId, cardId));
    }

    @Transactional
    public CardDto resetProgress(Long userId, Long cardId) {
        Card card = getOwnCard(userId, cardId);
        card.resetProgress();
        return CardDto.from(card);
    }

    @Transactional(readOnly = true)
    public List<ReviewHistoryDto> getHistory(Long userId, Long cardId) {
        Card card = getOwnCard(userId, cardId);
        return reviewRepository.findByCardIdOrderByReviewedAt(card.getId()).stream()
                .map(ReviewHistoryDto::from)
                .toList();
    }

    private Card getOwnCard(Long userId, Long cardId) {
        return cardRepository.findByIdAndUserId(cardId, userId)
                .orElseThrow(() -> ApiException.notFound("Карточка не найдена"));
    }

    private Long checkDeck(Long userId, Long deckId, String language) {
        if (deckId == null) {
            return null;
        }
        Deck deck = deckRepository.findByIdAndUserId(deckId, userId)
                .orElseThrow(() -> ApiException.badRequest("Набор не найден"));
        if (!deck.getLanguage().equals(language)) {
            throw ApiException.badRequest("Набор относится к другому языку");
        }
        return deck.getId();
    }
}
