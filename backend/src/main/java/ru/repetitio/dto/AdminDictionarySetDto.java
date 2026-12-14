package ru.repetitio.dto;

import ru.repetitio.model.DictionarySet;

public record AdminDictionarySetDto(Long id, String language, String nativeLanguage, String title,
                                    String description, String level, long wordCount) {

    public static AdminDictionarySetDto from(DictionarySet set, long wordCount) {
        return new AdminDictionarySetDto(set.getId(), set.getLanguage(), set.getNativeLanguage(), set.getTitle(),
                set.getDescription(), set.getLevel(), wordCount);
    }
}
