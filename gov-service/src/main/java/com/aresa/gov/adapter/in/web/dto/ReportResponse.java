package com.aresa.gov.adapter.in.web.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.aresa.gov.application.port.in.ReportView;

/** Phản hồi API; cố ý không có reporterId. */
public record ReportResponse(UUID id, String targetType, UUID targetId, String reasonCode, String status,
        OffsetDateTime createdAt) {

    public static ReportResponse from(ReportView view) {
        return new ReportResponse(view.id(), view.targetType().name(), view.targetId(), view.reasonCode(),
                view.status().name(), view.createdAt());
    }
}
