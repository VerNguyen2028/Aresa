package com.aresa.rec.application.port.out;

import com.aresa.rec.entity.ApplicantEntity;
import java.util.Optional;
import java.util.UUID;

public interface Applicants {
    int ensureApplicant(UUID id, UUID userId);
    Optional<ApplicantEntity> lockByCandidateUserId(UUID userId);
}
