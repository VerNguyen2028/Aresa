package com.aresa.org.adapter.out.persistence;

import com.aresa.org.application.port.out.VerificationRequests;
import com.aresa.org.dto.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import com.aresa.org.entity.PageVerificationRequestEntity;
import com.aresa.org.model.VerificationStatus;
import com.aresa.org.model.CompanyStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PageVerificationRequestRepository extends JpaRepository<PageVerificationRequestEntity, UUID>, VerificationRequests {
    Page<PageVerificationRequestEntity> findByStatus(VerificationStatus status, Pageable pageable);
    Page<PageVerificationRequestEntity> findByStatusAndCompany_Status(
            VerificationStatus status, CompanyStatus companyStatus, Pageable pageable);

    @Override
    default PageResponse<PageVerificationRequestEntity> findByStatus(VerificationStatus status, int page, int size) {
        return JpaPages.result(findByStatus(status, PageRequest.of(page, size, Sort.by("submittedAt", "companyId"))));
    }

    @Override
    default PageResponse<PageVerificationRequestEntity> findByStatuses(VerificationStatus status, CompanyStatus companyStatus, int page, int size) {
        return JpaPages.result(findByStatusAndCompany_Status(status, companyStatus, PageRequest.of(page, size, Sort.by("submittedAt", "companyId"))));
    }

    @Override
    default PageVerificationRequestEntity store(PageVerificationRequestEntity value) {
        return saveAndFlush(value);
    }

    @Override
    default Optional<PageVerificationRequestEntity> load(UUID id) {
        return findById(id);
    }
}
