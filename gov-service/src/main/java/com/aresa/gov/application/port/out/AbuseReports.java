package com.aresa.gov.application.port.out;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.aresa.gov.domain.model.AbuseReport;
import com.aresa.gov.domain.model.ReportStatus;
import com.aresa.gov.domain.model.ReportTargetType;

/** Cổng ra: nơi lưu báo cáo (hiện do adapter JPA/PostgreSQL thực hiện). */
public interface AbuseReports {
    Optional<AbuseReport> findPending(UUID reporterId, ReportTargetType targetType, UUID targetId);

    List<AbuseReport> findAll();

    List<AbuseReport> findByStatus(ReportStatus status);

    /** Chỉ hỗ trợ tạo mới; trả về bản ghi đã có id và createdAt. */
    AbuseReport save(AbuseReport report);
}
