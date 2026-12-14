package ru.repetitio.model;

import java.util.Locale;
import java.util.Optional;

/**
 * Поддерживаемые языки. В базе хранится код (en, de...),
 * форма в родительном падеже нужна для текста уведомлений.
 */
public enum Language {
    RU("русский", "русского"),
    EN("английский", "английского"),
    DE("немецкий", "немецкого"),
    FR("французский", "французского"),
    ES("испанский", "испанского"),
    IT("итальянский", "итальянского");

    private final String title;
    private final String genitive;

    Language(String title, String genitive) {
        this.title = title;
        this.genitive = genitive;
    }

    public String code() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String getTitle() {
        return title;
    }

    public String getGenitive() {
        return genitive;
    }

    public static Optional<Language> byCode(String code) {
        if (code == null) {
            return Optional.empty();
        }
        for (Language language : values()) {
            if (language.code().equalsIgnoreCase(code.trim())) {
                return Optional.of(language);
            }
        }
        return Optional.empty();
    }
}
