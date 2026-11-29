package com.aresa.adapter.out.persistence;

import com.aresa.adapter.out.persistence.entity.PersistenceEntityMapper;
import com.aresa.adapter.out.persistence.repository.OutboxEventRepository;
import com.aresa.application.port.out.OutboxStore;
import com.aresa.domain.OutboxEvent;
import java.util.Objects;
import org.springframework.stereotype.Repository;

@Repository
public class OutboxPersistenceAdapter implements OutboxStore {
    private final OutboxEventRepository repository;

    public OutboxPersistenceAdapter(OutboxEventRepository repository) {
        this.repository = repository;
    }

    @Override
    public OutboxEvent appendEvent(OutboxEvent event) {
        return PersistenceEntityMapper.toDomain(
                repository.save(Objects.requireNonNull(PersistenceEntityMapper.toEntity(event))));
    }
}
