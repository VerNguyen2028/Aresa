package com.aresa.org.application.dto;

import com.aresa.org.domain.model.CompanyPage;
import java.time.Instant;
import java.util.UUID;

public record CompanyManagementResponse(CompanyResponse company, UUID accountId,
        String contactEmail, String contactPhone, UUID createdByUserId, Long version,
        Instant verifiedAt, Instant deactivatedAt, String deactivationReason) {
    public static CompanyManagementResponse from(CompanyPage company) {
        return new CompanyManagementResponse(CompanyResponse.from(company), company.getAccountId(),
                company.getContactEmail(), company.getContactPhone(), company.getCreatedByUserId(),
                company.getVersion(), company.getVerifiedAt(), company.getDeactivatedAt(),
                company.getDeactivationReason());
    }
}
