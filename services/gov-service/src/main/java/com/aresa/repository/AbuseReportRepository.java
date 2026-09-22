package com.aresa.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.AbuseReport;
import com.aresa.entity.ReportStatus;
import com.aresa.entity.ReportTargetType;

public interface AbuseReportRepository extends JpaRepository<AbuseReport, UUID> {

    Optional<AbuseReport> findByReporterIdAndTargetTypeAndTargetIdAndStatus(
            UUID reporterId, ReportTargetType targetType, UUID targetId, ReportStatus status);

    List<AbuseReport> findByStatus(ReportStatus status);
}
