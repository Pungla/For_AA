package ru.repetitio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.repetitio.model.NotificationLog;
import ru.repetitio.model.NotificationType;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface NotificationLogRepository extends JpaRepository<NotificationLog, Long> {

    boolean existsByUserIdAndTypeInAndSentAtGreaterThanEqual(Long userId, Collection<NotificationType> types,
                                                             Instant from);

    @Query("select max(n.sentAt) from NotificationLog n where n.userId = :userId and n.type = :type")
    Instant findLastSentAt(@Param("userId") Long userId, @Param("type") NotificationType type);

    List<NotificationLog> findByUserIdOrderBySentAtDesc(Long userId);

    List<NotificationLog> findTop5ByUserIdOrderBySentAtDesc(Long userId);

    long countBySentAtGreaterThanEqualAndTypeNot(Instant from, NotificationType type);

    long countBySentAtGreaterThanEqualAndTypeNotAndDeliveredGreaterThan(Instant from, NotificationType type,
                                                                       int delivered);
}
