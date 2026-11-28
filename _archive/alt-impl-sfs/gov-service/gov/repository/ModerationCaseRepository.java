package com.aresa.gov.repository;

import com.aresa.gov.domain.CaseStatus;
import com.aresa.gov.domain.ModerationCase;
import com.aresa.gov.domain.TargetType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ModerationCaseRepository extends JpaRepository<ModerationCase, UUID> {
    Optional<ModerationCase> findFirstByTargetTypeAndTargetIdAndStatus(TargetType type, String targetId, CaseStatus status);

    Page<ModerationCase> findByStatus(CaseStatus status, Pageable pageable);

    long countByStatus(CaseStatus status);
}
