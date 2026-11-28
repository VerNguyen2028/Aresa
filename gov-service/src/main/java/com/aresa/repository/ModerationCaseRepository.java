package com.aresa.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.CaseStatus;
import com.aresa.entity.ModerationCase;
import com.aresa.entity.ReportTargetType;

public interface ModerationCaseRepository extends JpaRepository<ModerationCase, UUID> {

    Optional<ModerationCase> findByTargetTypeAndTargetIdAndStatus(
            ReportTargetType targetType, UUID targetId, CaseStatus status);

    List<ModerationCase> findByStatus(CaseStatus status);
}
