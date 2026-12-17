package com.aresa.core.port.out;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.aresa.core.model.Education;

public interface EducationStore {

    <S extends Education> S save(S entity);

    List<Education> findByAccountId(UUID accountId);

    Optional<Education> findByIdAndAccountId(UUID id, UUID accountId);

    void delete(Education education);
}
