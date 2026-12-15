package com.aresa.org.application.port.in;

import com.aresa.org.adapter.out.med.MedMediaClient.MediaPayload;
import com.aresa.org.application.dto.*;
import com.aresa.org.domain.model.VerificationStatus;
import com.aresa.org.security.Actor;
import java.util.UUID;

public interface CompanyUseCases {
    PageResponse<CompanyResponse> list(int page, int size);
    CompanyResponse get(UUID companyId);
    byte[] publicLogo(UUID fileId);
    default MediaPayload verificationDocument(UUID companyId, Actor actor) {
        throw new UnsupportedOperationException();
    }
    PageResponse<CompanyManagementResponse> managedCompanies(int page, int size, Actor actor);
    CompanyManagementResponse manage(UUID companyId, Actor actor);
    RecruitmentAccessResponse recruitmentAccess(UUID companyId, Actor actor);
    CompanyManagementResponse create(CompanyProfileRequest request, Actor actor);
    CompanyManagementResponse update(UUID companyId, UpdateCompanyRequest request, Actor actor);
    VerificationResponse verification(UUID companyId, Actor actor);
    VerificationResponse submitVerification(UUID companyId, VerificationSubmissionRequest request, Actor actor);
    PageResponse<VerificationResponse> verificationQueue(VerificationStatus status, int page, int size, Actor actor);
    VerificationResponse decide(UUID companyId, VerificationDecisionRequest request, Actor actor);
    CompanyManagementResponse deactivate(UUID companyId, DeactivateCompanyRequest request, Actor actor);
}
