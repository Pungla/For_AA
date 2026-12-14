package ru.repetitio.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import ru.repetitio.model.Card;
import ru.repetitio.model.CardStatus;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CardRepository extends JpaRepository<Card, Long> {

    List<Card> findByUserIdAndLanguageOrderByCreatedAtDescIdDesc(Long userId, String language);

    Optional<Card> findByIdAndUserId(Long id, Long userId);

    long countByUserIdAndLanguage(Long userId, String language);

    long countByUserIdAndLanguageAndStatus(Long userId, String language, CardStatus status);

    long countByDeckId(Long deckId);

    @Query("""
            select count(c) from Card c
            where c.deckId = :deckId
              and c.status <> ru.repetitio.model.CardStatus.NEW
              and c.nextReviewAt <= :time
            """)
    long countDueInDeck(@Param("deckId") Long deckId, @Param("time") Instant time);

    /*
     * Карточки, которые пора повторять. Новые сюда не входят.
     * Карточки после ответа «Не помню» (LEARNING) берём немного раньше срока - до learningUntil,
     * иначе пользователь закончил бы занятие, а через пару минут получил бы о них уведомление.
     */
    @Query("""
            select c from Card c
            where c.userId = :userId and c.language = :language
              and c.status <> ru.repetitio.model.CardStatus.NEW
              and (c.nextReviewAt <= :time
                   or (c.status = ru.repetitio.model.CardStatus.LEARNING and c.nextReviewAt <= :learningUntil))
              and (:deckId is null or c.deckId = :deckId)
            order by c.nextReviewAt
            """)
    List<Card> findDue(@Param("userId") Long userId, @Param("language") String language,
                       @Param("deckId") Long deckId, @Param("time") Instant time,
                       @Param("learningUntil") Instant learningUntil, Pageable pageable);

    @Query("""
            select c from Card c
            where c.userId = :userId and c.language = :language
              and c.status = ru.repetitio.model.CardStatus.NEW
              and (:deckId is null or c.deckId = :deckId)
            order by c.createdAt, c.id
            """)
    List<Card> findNew(@Param("userId") Long userId, @Param("language") String language,
                       @Param("deckId") Long deckId, Pageable pageable);

    @Query("""
            select count(c) from Card c
            where c.userId = :userId and c.language = :language
              and c.status <> ru.repetitio.model.CardStatus.NEW
              and c.nextReviewAt <= :time
            """)
    long countDue(@Param("userId") Long userId, @Param("language") String language, @Param("time") Instant time);

    @Query("""
            select count(c) from Card c
            where c.userId = :userId and c.language = :language
              and c.status <> ru.repetitio.model.CardStatus.NEW
              and (c.nextReviewAt <= :time
                   or (c.status = ru.repetitio.model.CardStatus.LEARNING and c.nextReviewAt <= :learningUntil))
            """)
    long countDueForStudy(@Param("userId") Long userId, @Param("language") String language,
                          @Param("time") Instant time, @Param("learningUntil") Instant learningUntil);

    // карточки, о сроке повторения которых ещё не напоминали
    @Query("""
            select c from Card c
            where c.userId = :userId and c.language = :language
              and c.status <> ru.repetitio.model.CardStatus.NEW
              and (c.nextReviewAt <= :time
                   or (c.status = ru.repetitio.model.CardStatus.LEARNING and c.nextReviewAt <= :learningUntil))
              and (c.notifiedAt is null or c.notifiedAt < c.nextReviewAt)
            order by c.nextReviewAt
            """)
    List<Card> findToNotify(@Param("userId") Long userId, @Param("language") String language,
                            @Param("time") Instant time, @Param("learningUntil") Instant learningUntil);

    @Transactional
    @Modifying
    @Query("update Card c set c.notifiedAt = :time where c.id in :ids")
    int markNotified(@Param("ids") Collection<Long> ids, @Param("time") Instant time);

    @Query("""
            select c.status as status, count(c) as total from Card c
            where c.userId = :userId and c.language = :language
            group by c.status
            """)
    List<StatusCount> countByStatus(@Param("userId") Long userId, @Param("language") String language);

    @Query("""
            select c.nextReviewAt from Card c
            where c.userId = :userId and c.language = :language
              and c.status <> ru.repetitio.model.CardStatus.NEW
              and c.nextReviewAt < :until
            """)
    List<Instant> findReviewTimesBefore(@Param("userId") Long userId, @Param("language") String language,
                                        @Param("until") Instant until);

    @Query("""
            select min(c.nextReviewAt) from Card c
            where c.userId = :userId and c.language = :language
              and c.status <> ru.repetitio.model.CardStatus.NEW
              and c.nextReviewAt > :time
            """)
    Instant findNextReviewAfter(@Param("userId") Long userId, @Param("language") String language,
                                @Param("time") Instant time);

    @Query("""
            select c.deckId as id, count(c) as total from Card c
            where c.userId = :userId and c.deckId is not null
            group by c.deckId
            """)
    List<IdCount> countByDeck(@Param("userId") Long userId);

    @Query("""
            select c.deckId as id, count(c) as total from Card c
            where c.userId = :userId and c.deckId is not null
              and c.status <> ru.repetitio.model.CardStatus.NEW
              and c.nextReviewAt <= :time
            group by c.deckId
            """)
    List<IdCount> countDueByDeck(@Param("userId") Long userId, @Param("time") Instant time);

    @Query("select c.userId as id, count(c) as total from Card c group by c.userId")
    List<IdCount> countByUser();

    @Modifying
    @Query("delete from Card c where c.userId = :userId and c.deckId = :deckId")
    int deleteByDeck(@Param("userId") Long userId, @Param("deckId") Long deckId);
}
