package ru.repetitio.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Встроенный тематический словарь (заполняется миграцией V2).
 */
@Entity
@Table(name = "dictionary_sets")
@Getter
@Setter
@NoArgsConstructor
public class DictionarySet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String language;

    private String nativeLanguage;

    private String title;

    private String description;

    // уровень по шкале CEFR: A1, A2, B1...
    private String level;
}
