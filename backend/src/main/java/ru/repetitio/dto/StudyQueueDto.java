package ru.repetitio.dto;

import java.util.List;

public record StudyQueueDto(int dueCount, int newCount, List<StudyCardDto> cards) {
}
