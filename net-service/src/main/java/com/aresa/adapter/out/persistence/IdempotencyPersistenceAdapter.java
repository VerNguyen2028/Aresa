package com.aresa.adapter.out.persistence;

import com.aresa.adapter.out.persistence.entity.PersistenceEntityMapper;
import com.aresa.adapter.out.persistence.repository.IdempotencyRecordRepository;
import com.aresa.application.port.out.IdempotencyStore;
import com.aresa.domain.IdempotencyRecord;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class IdempotencyPersistenceAdapter implements IdempotencyStore {
    private final IdempotencyRecordRepository repository;

    public IdempotencyPersistenceAdapter(IdempotencyRecordRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<IdempotencyRecord> findByPrincipalIdAndActionAndTargetAndIdempotencyKey(
            String principalId, String action, String target, String idempotencyKey) {
        return repository.findByPrincipalIdAndActionAndTargetAndIdempotencyKey(
                        principalId, action, target, idempotencyKey)
                .map(PersistenceEntityMapper::toDomain);
    }

    @Override
    public IdempotencyRecord saveIdempotencyRecord(IdempotencyRecord record) {
        return PersistenceEntityMapper.toDomain(repository.saveAndFlush(
                Objects.requireNonNull(
                        PersistenceEntityMapper.toEntity(Objects.requireNonNull(record)))));
    }
}
