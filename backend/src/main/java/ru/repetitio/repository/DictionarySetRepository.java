package ru.repetitio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.repetitio.model.DictionarySet;

import java.util.List;

public interface DictionarySetRepository extends JpaRepository<DictionarySet, Long> {

    List<DictionarySet> findByLanguageAndNativeLanguageOrderById(String language, String nativeLanguage);

    List<DictionarySet> findAllByOrderByLanguageAscIdAsc();
}
