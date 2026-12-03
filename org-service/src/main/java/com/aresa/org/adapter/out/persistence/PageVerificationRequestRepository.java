package com.aresa.org.adapter.out.persistence;

import com.aresa.org.application.port.out.VerificationRequests;
import com.aresa.org.application.dto.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import com.aresa.org.adapter.out.persistence.entity.PageVerificationRequestEntity;
import com.aresa.org.domain.model.PageVerificationRequest;
import com.aresa.org.domain.model.VerificationStatus;
import com.aresa.org.domain.model.CompanyStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PageVerificationRequestRepository extends JpaRepository<PageVerificationRequestEntity, UUID>, VerificationRequests {
    Page<PageVerificationRequestEntity> findByStatus(VerificationStatus status, Pageable pageable);
    @Query("select request from PageVerificationRequestEntity request where request.status = :status "
            + "and exists (select 1 from CompanyPageEntity company where company.companyId = request.companyId "
            + "and company.status = :companyStatus)")
    Page<PageVerificationRequestEntity> findByStatusAndCompanyStatus(
            @Param("status") VerificationStatus status, @Param("companyStatus") CompanyStatus companyStatus,
            Pageable pageable);

    @Override
    default PageResponse<PageVerificationRequest> findByStatus(VerificationStatus status, int page, int size) {
        return JpaPages.result(findByStatus(status, PageRequest.of(page, size, Sort.by("submittedAt", "companyId")))).map(PageVerificationRequestEntity::toDomain);
    }

    @Override
    default PageResponse<PageVerificationRequest> findByStatuses(VerificationStatus status, CompanyStatus companyStatus, int page, int size) {
        return JpaPages.result(findByStatusAndCompanyStatus(status, companyStatus,
                PageRequest.of(page, size, Sort.by("submittedAt", "companyId")))).map(PageVerificationRequestEntity::toDomain);
    }

    @Override
    default PageVerificationRequest store(PageVerificationRequest value) {
        return saveAndFlush(PageVerificationRequestEntity.from(value)).toDomain();
    }

    @Override
    default Optional<PageVerificationRequest> load(UUID id) {
        return findById(id).map(PageVerificationRequestEntity::toDomain);
    }
}
