package ru.repetitio.repository;

import ru.repetitio.model.CardStatus;

public interface StatusCount {

    CardStatus getStatus();

    Long getTotal();
}
