package com.aresa.gov.adapter.out.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.gov.domain.model.CaseStatus;
import com.aresa.gov.domain.model.ReportTargetType;

public interface ModerationCaseJpa extends JpaRepository<ModerationCaseEntity, UUID> {
    Optional<ModerationCaseEntity> findByTargetTypeAndTargetIdAndStatus(
            ReportTargetType targetType, UUID targetId, CaseStatus status);
}
