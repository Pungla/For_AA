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

/**
 * Одна запись истории повторений.
 */
@Entity
@Table(name = "review_history")
@Getter
@Setter
@NoArgsConstructor
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long cardId;

    private Long userId;

    @Enumerated(EnumType.STRING)
    private Rating rating;

    private Instant reviewedAt;

    private Instant nextReviewAt;

    private int intervalMinutes;
}
