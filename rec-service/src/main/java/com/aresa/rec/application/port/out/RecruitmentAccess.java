package com.aresa.rec.application.port.out;

import com.aresa.rec.security.Actor;
import java.util.UUID;

public interface RecruitmentAccess {
    CompanyAccess requireRecruiter(UUID companyId, Actor actor);
    CompanyAccess requirePublicRecruiting(UUID companyId);

    record CompanyAccess(UUID companyId, String name, boolean verified, boolean canRecruit) {}
}
