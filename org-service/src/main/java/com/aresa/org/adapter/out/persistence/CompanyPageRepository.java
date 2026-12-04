package com.aresa.org.adapter.out.persistence;

import com.aresa.org.application.port.out.CompanyPages;
import com.aresa.org.application.dto.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import com.aresa.org.adapter.out.persistence.entity.CompanyPageEntity;
import com.aresa.org.domain.model.CompanyPage;
import com.aresa.org.domain.model.CompanyStatus;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CompanyPageRepository extends JpaRepository<CompanyPageEntity, UUID>, CompanyPages {
    @Query("select company from CompanyPageEntity company where company.companyId = :companyId")
    Optional<CompanyPageEntity> findByCompanyIdEntity(@Param("companyId") UUID companyId);

    @Override
    @Query(value = """
            SELECT logo.png FROM company_logo logo
            WHERE logo.file_id = :fileId AND EXISTS (
                SELECT 1 FROM company_page company
                WHERE company.logo_file_id = logo.file_id AND company.status = 'VERIFIED'
            )
            """, nativeQuery = true)
    Optional<byte[]> findPublicLogo(@Param("fileId") UUID fileId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select company from CompanyPageEntity company where company.companyId = :companyId")
    Optional<CompanyPageEntity> findForUpdateEntity(@Param("companyId") UUID companyId);

    Page<CompanyPageEntity> findByStatus(CompanyStatus status, Pageable pageable);

    Page<CompanyPageEntity> findByCreatedByUserId(UUID userId, Pageable pageable);

    @Override
    default PageResponse<CompanyPage> findVerified(int page, int size) {
        return JpaPages.result(findByStatus(CompanyStatus.VERIFIED, PageRequest.of(page, size, Sort.by("name", "companyId")))).map(CompanyPageEntity::toDomain);
    }

    @Override
    default PageResponse<CompanyPage> findAll(int page, int size) {
        return JpaPages.result(findAll(PageRequest.of(page, size, Sort.by("createdAt", "companyId")))).map(CompanyPageEntity::toDomain);
    }

    @Override
    default PageResponse<CompanyPage> findByCreatedByUserId(UUID userId, int page, int size) {
        return JpaPages.result(findByCreatedByUserId(userId, PageRequest.of(page, size, Sort.by("createdAt", "companyId")))).map(CompanyPageEntity::toDomain);
    }

    @Override
    default CompanyPage store(CompanyPage value) {
        return saveAndFlush(CompanyPageEntity.from(value)).toDomain();
    }

    @Override
    default Optional<CompanyPage> findByCompanyId(UUID companyId) {
        return findByCompanyIdEntity(companyId).map(CompanyPageEntity::toDomain);
    }

    @Override
    default Optional<CompanyPage> findForUpdate(UUID companyId) {
        return findForUpdateEntity(companyId).map(CompanyPageEntity::toDomain);
    }
}
