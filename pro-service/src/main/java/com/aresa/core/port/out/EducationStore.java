package com.aresa.core.port.out;

import java.util.List;
import java.util.UUID;

import com.aresa.core.model.Education;

public interface EducationStore {

    <S extends Education> S save(S entity);

    List<Education> findByAccountId(UUID accountId);
}
