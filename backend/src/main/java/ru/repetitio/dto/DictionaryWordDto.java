package ru.repetitio.dto;

import ru.repetitio.model.DictionaryWord;

public record DictionaryWordDto(Long id, String word, String translation, String transcription, String example) {

    public static DictionaryWordDto from(DictionaryWord word) {
        return new DictionaryWordDto(word.getId(), word.getWord(), word.getTranslation(), word.getTranscription(),
                word.getExample());
    }
}
