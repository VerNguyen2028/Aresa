package com.aresa.core.port.out;

import java.util.UUID;

public interface RecruitmentApplications {
    Application forRecruiter(UUID applicationId, String token);

    record Application(UUID id, UUID candidateId, UUID companyId,
                       String candidateName, String companyName, String jobTitle) {}
}
