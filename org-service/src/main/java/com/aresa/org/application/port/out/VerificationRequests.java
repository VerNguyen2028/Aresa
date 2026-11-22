package com.aresa.org.application.port.out;

import com.aresa.org.dto.PageResponse;
import com.aresa.org.entity.PageVerificationRequestEntity;
import com.aresa.org.model.CompanyStatus;
import com.aresa.org.model.VerificationStatus;
import java.util.Optional;
import java.util.UUID;

public interface VerificationRequests {
    Optional<PageVerificationRequestEntity> load(UUID companyId);
    PageResponse<PageVerificationRequestEntity> findByStatus(VerificationStatus status, int page, int size);
    PageResponse<PageVerificationRequestEntity> findByStatuses(
            VerificationStatus status, CompanyStatus companyStatus, int page, int size);
    PageVerificationRequestEntity store(PageVerificationRequestEntity verification);
}
