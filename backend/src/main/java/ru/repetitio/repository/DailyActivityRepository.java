package ru.repetitio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.repetitio.model.DailyActivity;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DailyActivityRepository extends JpaRepository<DailyActivity, Long> {

    Optional<DailyActivity> findByUserIdAndActivityDate(Long userId, LocalDate activityDate);

    List<DailyActivity> findByUserIdAndActivityDateGreaterThanEqualOrderByActivityDate(Long userId, LocalDate from);

    @Query("""
            select d.activityDate from DailyActivity d
            where d.userId = :userId and d.reviews > 0
            order by d.activityDate
            """)
    List<LocalDate> findActiveDays(@Param("userId") Long userId);

    @Query("select max(d.activityDate) from DailyActivity d where d.userId = :userId and d.reviews > 0")
    LocalDate findLastActiveDay(@Param("userId") Long userId);

    @Query("select count(distinct d.userId) from DailyActivity d where d.activityDate >= :from and d.reviews > 0")
    long countActiveUsersSince(@Param("from") LocalDate from);
}
