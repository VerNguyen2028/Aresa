package com.aresa.org.application.port.out;

import com.aresa.org.dto.PageResponse;
import com.aresa.org.entity.CompanyPageEntity;
import com.aresa.org.model.CompanyStatus;
import java.util.Optional;
import java.util.UUID;

public interface CompanyPages {
    Optional<CompanyPageEntity> findByCompanyId(UUID companyId);
    Optional<CompanyPageEntity> findForUpdate(UUID companyId);
    PageResponse<CompanyPageEntity> findByStatus(CompanyStatus status, int page, int size);
    PageResponse<CompanyPageEntity> findAll(int page, int size);
    PageResponse<CompanyPageEntity> findByCreatedByUserId(UUID userId, int page, int size);
    CompanyPageEntity store(CompanyPageEntity company);
}
