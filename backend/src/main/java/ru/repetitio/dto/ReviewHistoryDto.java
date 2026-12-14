package ru.repetitio.dto;

import ru.repetitio.model.Rating;
import ru.repetitio.model.Review;

import java.time.Instant;

public record ReviewHistoryDto(Rating rating, Instant reviewedAt, Instant nextReviewAt, int intervalMinutes) {

    public static ReviewHistoryDto from(Review review) {
        return new ReviewHistoryDto(review.getRating(), review.getReviewedAt(), review.getNextReviewAt(),
                review.getIntervalMinutes());
    }
}
