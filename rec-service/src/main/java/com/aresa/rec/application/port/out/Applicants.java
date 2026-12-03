package com.aresa.rec.application.port.out;

import com.aresa.rec.domain.model.Applicant;
import java.util.Optional;
import java.util.UUID;

public interface Applicants {
    int ensureApplicant(UUID id, UUID userId);
    Optional<Applicant> lockByCandidateUserId(UUID userId);
}
