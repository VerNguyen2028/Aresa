package com.aresa.org.application.port.out;

import com.aresa.org.application.dto.PageResponse;
import com.aresa.org.domain.model.PageVerificationRequest;
import com.aresa.org.domain.model.CompanyStatus;
import com.aresa.org.domain.model.VerificationStatus;
import java.util.Optional;
import java.util.UUID;

public interface VerificationRequests {
    Optional<PageVerificationRequest> load(UUID companyId);
    PageResponse<PageVerificationRequest> findByStatus(VerificationStatus status, int page, int size);
    PageResponse<PageVerificationRequest> findByStatuses(
            VerificationStatus status, CompanyStatus companyStatus, int page, int size);
    PageVerificationRequest store(PageVerificationRequest verification);
}
