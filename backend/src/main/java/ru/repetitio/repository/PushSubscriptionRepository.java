package ru.repetitio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.repetitio.model.PushSubscription;

import java.util.List;
import java.util.Optional;

public interface PushSubscriptionRepository extends JpaRepository<PushSubscription, Long> {

    Optional<PushSubscription> findByEndpoint(String endpoint);

    List<PushSubscription> findByUserIdAndActiveTrue(Long userId);

    long countByUserIdAndActiveTrue(Long userId);

    long countByActiveTrue();
}
