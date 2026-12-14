package ru.repetitio.repository;

/**
 * Проекция для запросов вида "select x.id, count(...) ... group by x.id".
 */
public interface IdCount {

    Long getId();

    Long getTotal();
}
