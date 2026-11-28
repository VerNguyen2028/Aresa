package com.aresa.gov.repository;

import com.aresa.gov.domain.AbuseReport;
import com.aresa.gov.domain.ReportStatus;
import com.aresa.gov.domain.TargetType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AbuseReportRepository extends JpaRepository<AbuseReport, UUID> {

    Optional<AbuseReport> findByReporterIdAndOperationId(String reporterId, String operationId);

    Optional<AbuseReport> findByPendingKey(String pendingKey);

    long countByReporterIdAndTargetTypeAndTargetIdAndCreatedAtAfter(
            String reporterId, TargetType type, String targetId, Instant after);

    List<AbuseReport> findByCaseId(UUID caseId);

    long countByStatus(ReportStatus status);

    /** Advisory lock theo transaction: tuần tự hóa kiểm tra quota/trùng/tạo case. Chỉ gọi trong @Transactional. */
    @Query(value = "select 1 from (select pg_advisory_xact_lock(hashtext(:key))) t", nativeQuery = true)
    Integer lock(@Param("key") String key);
}
