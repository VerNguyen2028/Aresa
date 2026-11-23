package com.aresa.adapter.out.persistence;

import com.aresa.adapter.out.persistence.repository.ProcessedEventRepository;
import com.aresa.application.port.out.ProcessedEventStore;
import com.aresa.domain.ProcessedEvent;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
@Transactional
public class ProcessedEventPersistenceAdapter implements ProcessedEventStore {
    private final ProcessedEventRepository processedEvents;

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(String id) {
        return processedEvents.existsById(Objects.requireNonNull(id));
    }

    @Override
    public ProcessedEvent save(ProcessedEvent event) {
        return PersistenceMapper.toDomain(
                processedEvents.saveAndFlush(
                        Objects.requireNonNull(PersistenceMapper.toEntity(Objects.requireNonNull(event)))));
    }
}
