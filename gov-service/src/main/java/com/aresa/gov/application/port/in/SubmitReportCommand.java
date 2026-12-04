package com.aresa.gov.application.port.in;

import java.util.UUID;

import com.aresa.gov.domain.model.ReportTargetType;

public record SubmitReportCommand(UUID reporterId, ReportTargetType targetType, UUID targetId,
        String reasonCode, String description) {
}
