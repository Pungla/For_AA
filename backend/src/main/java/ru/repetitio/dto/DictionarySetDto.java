package ru.repetitio.dto;

import ru.repetitio.model.DictionarySet;

public record DictionarySetDto(Long id, String title, String description, String level, long wordCount,
                               boolean added) {

    public static DictionarySetDto from(DictionarySet set, long wordCount, boolean added) {
        return new DictionarySetDto(set.getId(), set.getTitle(), set.getDescription(), set.getLevel(),
                wordCount, added);
    }
}
