package ru.repetitio.dto;

import java.time.LocalDate;

public record ForecastDayDto(LocalDate date, long cards) {
}
