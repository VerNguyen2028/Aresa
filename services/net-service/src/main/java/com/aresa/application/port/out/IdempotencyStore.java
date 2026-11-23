package com.aresa.application.port.out;

import com.aresa.adapter.out.persistence.entity.IdempotencyRecord;
import java.util.Optional;

public interface IdempotencyStore {
    Optional<IdempotencyRecord> findByPrincipalIdAndActionAndTargetAndIdempotencyKey(
        String principalId, String action, String target, String idempotencyKey);
    IdempotencyRecord saveIdempotencyRecord(IdempotencyRecord record);
}