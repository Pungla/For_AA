package ru.repetitio.dto;

import java.util.List;

public record DictionaryDetailsDto(Long id, String language, String title, String description, String level,
                                   boolean added, List<DictionaryWordDto> words) {
}
