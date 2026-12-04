package com.aresa.org.application.port.out;

import com.aresa.org.application.dto.PageResponse;
import com.aresa.org.domain.model.CompanyPage;
import java.util.Optional;
import java.util.UUID;

public interface CompanyPages {
    Optional<CompanyPage> findByCompanyId(UUID companyId);
    Optional<byte[]> findPublicLogo(UUID fileId);
    Optional<CompanyPage> findForUpdate(UUID companyId);
    PageResponse<CompanyPage> findVerified(int page, int size);
    PageResponse<CompanyPage> findAll(int page, int size);
    PageResponse<CompanyPage> findByCreatedByUserId(UUID userId, int page, int size);
    CompanyPage store(CompanyPage company);
}
