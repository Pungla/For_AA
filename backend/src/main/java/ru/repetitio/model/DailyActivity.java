package ru.repetitio.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "daily_activity")
@Getter
@Setter
@NoArgsConstructor
public class DailyActivity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;

    private LocalDate activityDate;

    private int reviews;

    private int correct;

    private int newCards;

    public DailyActivity(Long userId, LocalDate activityDate) {
        this.userId = userId;
        this.activityDate = activityDate;
    }
}
