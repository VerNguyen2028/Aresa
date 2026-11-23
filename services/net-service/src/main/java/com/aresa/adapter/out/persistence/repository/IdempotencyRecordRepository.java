package com.aresa.adapter.out.persistence.repository;

import com.aresa.application.port.out.IdempotencyStore;

import java.util.Objects;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.adapter.out.persistence.entity.IdempotencyRecord;

public interface IdempotencyRecordRepository extends JpaRepository<IdempotencyRecord, String>, IdempotencyStore {

    Optional<IdempotencyRecord> findByPrincipalIdAndActionAndTargetAndIdempotencyKey(
            String principalId, String action, String target, String idempotencyKey);

    @Override default IdempotencyRecord saveIdempotencyRecord(IdempotencyRecord record) {
        return saveAndFlush(Objects.requireNonNull(record));
    }
}
