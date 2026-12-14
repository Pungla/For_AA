package ru.repetitio.dto;

import java.time.LocalDate;

public record DayActivityDto(LocalDate date, int reviews, int correct) {
}
