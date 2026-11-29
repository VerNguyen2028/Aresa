package com.aresa.application.port.out;

import com.aresa.domain.ProcessedEvent;

public interface ProcessedEventStore {
    boolean existsById(String id);
    ProcessedEvent save(ProcessedEvent event);
}