package com.aresa.core.port.out;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.aresa.core.model.FieldVisibility;

public interface FieldVisibilityStore {

    <S extends FieldVisibility> S save(S entity);

    List<FieldVisibility> findByAccountId(UUID accountId);

    Optional<FieldVisibility> findByAccountIdAndFieldName(UUID accountId, String fieldName);
}
