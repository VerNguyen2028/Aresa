package com.aresa.gov.adapter.out.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.gov.domain.model.ReportStatus;
import com.aresa.gov.domain.model.ReportTargetType;

public interface AbuseReportJpa extends JpaRepository<AbuseReportEntity, UUID> {
    Optional<AbuseReportEntity> findByReporterIdAndTargetTypeAndTargetIdAndStatus(
            UUID reporterId, ReportTargetType targetType, UUID targetId, ReportStatus status);

    List<AbuseReportEntity> findByStatus(ReportStatus status);
}
