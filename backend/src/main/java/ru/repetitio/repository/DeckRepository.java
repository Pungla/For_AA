package ru.repetitio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.repetitio.model.Deck;

import java.util.List;
import java.util.Optional;

public interface DeckRepository extends JpaRepository<Deck, Long> {

    List<Deck> findByUserIdAndLanguageOrderByCreatedAtDescIdDesc(Long userId, String language);

    Optional<Deck> findByIdAndUserId(Long id, Long userId);

    Optional<Deck> findFirstByUserIdAndSourceSetId(Long userId, Long sourceSetId);

    List<Deck> findByUserIdAndSourceSetIdIsNotNull(Long userId);
}
