package ru.repetitio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import ru.repetitio.model.DictionaryWord;

import java.util.List;

public interface DictionaryWordRepository extends JpaRepository<DictionaryWord, Long> {

    List<DictionaryWord> findBySetIdOrderById(Long setId);

    long countBySetId(Long setId);

    @Query("select w.setId as id, count(w) as total from DictionaryWord w group by w.setId")
    List<IdCount> countBySet();
}
