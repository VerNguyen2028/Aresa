package com.aresa.org.adapter.out.persistence;

import com.aresa.org.application.port.out.CompanyPages;
import com.aresa.org.dto.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import com.aresa.org.entity.CompanyPageEntity;
import com.aresa.org.model.CompanyStatus;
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
    Optional<CompanyPageEntity> findByCompanyId(UUID companyId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select company from CompanyPageEntity company where company.companyId = :companyId")
    Optional<CompanyPageEntity> findForUpdate(@Param("companyId") UUID companyId);

    Page<CompanyPageEntity> findByStatus(CompanyStatus status, Pageable pageable);

    Page<CompanyPageEntity> findByCreatedByUserId(UUID userId, Pageable pageable);

    @Override
    default PageResponse<CompanyPageEntity> findByStatus(CompanyStatus status, int page, int size) {
        return JpaPages.result(findByStatus(status, PageRequest.of(page, size, Sort.by("name", "companyId"))));
    }

    @Override
    default PageResponse<CompanyPageEntity> findAll(int page, int size) {
        return JpaPages.result(findAll(PageRequest.of(page, size, Sort.by("createdAt", "companyId"))));
    }

    @Override
    default PageResponse<CompanyPageEntity> findByCreatedByUserId(UUID userId, int page, int size) {
        return JpaPages.result(findByCreatedByUserId(userId, PageRequest.of(page, size, Sort.by("createdAt", "companyId"))));
    }

    @Override
    default CompanyPageEntity store(CompanyPageEntity value) {
        return saveAndFlush(value);
    }
}
