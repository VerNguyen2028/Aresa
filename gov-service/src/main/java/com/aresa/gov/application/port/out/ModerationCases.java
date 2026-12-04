package com.aresa.gov.application.port.out;

import java.util.Optional;
import java.util.UUID;

import com.aresa.gov.domain.model.ModerationCase;
import com.aresa.gov.domain.model.ReportTargetType;

public interface ModerationCases {
    Optional<ModerationCase> findOpen(ReportTargetType targetType, UUID targetId);

    /** Chỉ hỗ trợ tạo mới; trả về case đã có id. */
    ModerationCase save(ModerationCase moderationCase);
}
