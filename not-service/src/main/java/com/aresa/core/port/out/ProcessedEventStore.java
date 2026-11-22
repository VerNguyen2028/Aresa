package com.aresa.core.port.out;

import java.util.UUID;

import com.aresa.core.model.ProcessedEvent;

public interface ProcessedEventStore {

    <S extends ProcessedEvent> S save(S entity);

    boolean existsById(UUID id);
}
