package com.aresa.gov.application.port.in;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.aresa.gov.domain.model.ReportStatus;
import com.aresa.gov.domain.model.ReportTargetType;

/** Dữ liệu trả ra ngoài: cố ý KHÔNG có reporterId. */
public record ReportView(UUID id, ReportTargetType targetType, UUID targetId, String reasonCode,
        ReportStatus status, OffsetDateTime createdAt) {
}
