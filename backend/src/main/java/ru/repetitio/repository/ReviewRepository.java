package ru.repetitio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.repetitio.model.Rating;
import ru.repetitio.model.Review;

import java.time.Instant;
import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    long countByUserId(Long userId);

    long countByUserIdAndRatingNot(Long userId, Rating rating);

    long countByReviewedAtGreaterThanEqual(Instant from);

    List<Review> findByCardIdOrderByReviewedAt(Long cardId);
}
