package com.aresa.core.port.out;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.aresa.core.model.Experience;

public interface ExperienceStore {

    <S extends Experience> S save(S entity);

    Optional<Experience> findById(UUID id);

    void delete(Experience entity);

    List<Experience> findByAccountIdOrderByStartDateDesc(UUID accountId);

    List<Experience> findByOrganizationIdAndCurrentTrue(UUID organizationId);
}
