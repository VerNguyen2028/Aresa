package com.aresa.core.port.out;

import java.util.Optional;
import java.util.UUID;

import com.aresa.core.model.PrimaryCvReference;

public interface PrimaryCvReferenceStore {

    <S extends PrimaryCvReference> S save(S entity);

    Optional<PrimaryCvReference> findById(UUID id);

    void delete(PrimaryCvReference entity);
}
