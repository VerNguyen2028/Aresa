package com.aresa.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;

import com.aresa.entity.AbuseReport;
import com.aresa.entity.ReportStatus;
import com.aresa.entity.ReportTargetType;

public interface AbuseReportRepository extends JpaRepository<AbuseReport, UUID> {

    Optional<AbuseReport> findByReporterIdAndTargetTypeAndTargetIdAndStatus(
            UUID reporterId, ReportTargetType targetType, UUID targetId, ReportStatus status);

    List<AbuseReport> findByStatus(ReportStatus status);

    long countByStatus(ReportStatus status);

    org.springframework.data.domain.Page<AbuseReport> findByStatus(ReportStatus status,
            org.springframework.data.domain.Pageable page);

    List<AbuseReport> findByModerationCase_Id(UUID caseId);

    /**
     * Advisory lock theo transaction: tuần tự hóa "kiểm tra báo cáo trùng / mở case" khi hai request đến cùng lúc
     * (Hibernate ddl-auto không tạo được partial unique index). Chỉ gọi trong @Transactional.
     */
    @Query(value = "select 1 from (select pg_advisory_xact_lock(hashtext(:key))) t", nativeQuery = true)
    Integer lock(@Param("key") String key);
}
