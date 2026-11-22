package com.aresa.core.port.in;

import java.util.List;
import java.util.UUID;

import com.aresa.dto.ExperienceRequest;
import com.aresa.core.model.Experience;

public interface ExperienceUseCase {

    List<Experience> list(UUID ownerId);

    Experience create(UUID ownerId, ExperienceRequest req);

    Experience update(UUID ownerId, UUID id, ExperienceRequest req);

    void delete(UUID ownerId, UUID id);

    List<Experience> listCompanyMembers(UUID companyId, int page, int size);
}
