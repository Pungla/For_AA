package ru.repetitio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import ru.repetitio.model.UserSettings;

import java.util.List;
import java.util.Optional;

public interface UserSettingsRepository extends JpaRepository<UserSettings, Long> {

    Optional<UserSettings> findByUserId(Long userId);

    // пользователи, которым вообще есть куда отправлять напоминания
    @Query("""
            select s from UserSettings s
            where s.notificationsEnabled = true
              and exists (select p.id from PushSubscription p where p.userId = s.userId and p.active = true)
            """)
    List<UserSettings> findWithActiveSubscriptions();
}
