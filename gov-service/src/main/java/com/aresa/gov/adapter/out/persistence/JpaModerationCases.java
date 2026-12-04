package com.aresa.gov.adapter.out.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.aresa.gov.application.port.out.ModerationCases;
import com.aresa.gov.domain.model.CaseStatus;
import com.aresa.gov.domain.model.ModerationCase;
import com.aresa.gov.domain.model.ReportTargetType;

@Component
class JpaModerationCases implements ModerationCases {

    private final ModerationCaseJpa cases;

    JpaModerationCases(ModerationCaseJpa cases) {
        this.cases = cases;
    }

    @Override
    public Optional<ModerationCase> findOpen(ReportTargetType targetType, UUID targetId) {
        return cases.findByTargetTypeAndTargetIdAndStatus(targetType, targetId, CaseStatus.OPEN)
                .map(JpaModerationCases::toDomain);
    }

    @Override
    public ModerationCase save(ModerationCase moderationCase) {
        if (moderationCase.getId() != null) {
            throw new UnsupportedOperationException("Chỉ hỗ trợ tạo case mới");
        }
        ModerationCaseEntity entity = new ModerationCaseEntity();
        entity.setTargetType(moderationCase.getTargetType());
        entity.setTargetId(moderationCase.getTargetId());
        entity.setStatus(moderationCase.getStatus());
        entity.setSource(moderationCase.getSource());
        entity.setReasonCode(moderationCase.getReasonCode());
        return toDomain(cases.save(entity));
    }

    private static ModerationCase toDomain(ModerationCaseEntity e) {
        return ModerationCase.restore(e.getId(), e.getTargetType(), e.getTargetId(), e.getStatus(),
                e.getSource(), e.getReasonCode(), e.getVersion(), e.getOpenedAt());
    }
}
