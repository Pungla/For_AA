package ru.repetitio.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "cards")
@Getter
@Setter
@NoArgsConstructor
public class Card {

    public static final double DEFAULT_EASE = 2.5;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;

    private Long deckId;

    private String language;

    private String word;

    private String translation;

    private String transcription;

    private String example;

    @Enumerated(EnumType.STRING)
    private CardStatus status;

    private Instant createdAt;

    private Instant nextReviewAt;

    private Instant lastReviewAt;

    // текущий интервал повторения в минутах (10 минут после ошибки, дальше - целые дни)
    private int intervalMinutes;

    // сколько раз подряд карточку вспомнили
    private int repetitionCount;

    // коэффициент лёгкости из SM-2: чем он меньше, тем сложнее карточка и тем медленнее растут интервалы
    private double easeFactor = DEFAULT_EASE;

    // сколько раз уже выученную карточку забыли
    private int lapses;

    // когда о карточке последний раз напоминали push-уведомлением;
    // если это было раньше nextReviewAt, о текущем сроке ещё не напоминали
    private Instant notifiedAt;

    public static Card create(Long userId, String language, Long deckId,
                              String word, String translation, String transcription, String example) {
        Card card = new Card();
        card.userId = userId;
        card.language = language;
        card.deckId = deckId;
        card.word = word;
        card.translation = translation;
        card.transcription = transcription;
        card.example = example;
        card.status = CardStatus.NEW;
        card.createdAt = Instant.now();
        // новая карточка сразу попадает в очередь изучения
        card.nextReviewAt = card.createdAt;
        return card;
    }

    public void resetProgress() {
        status = CardStatus.NEW;
        intervalMinutes = 0;
        repetitionCount = 0;
        easeFactor = DEFAULT_EASE;
        lapses = 0;
        lastReviewAt = null;
        nextReviewAt = Instant.now();
    }
}
