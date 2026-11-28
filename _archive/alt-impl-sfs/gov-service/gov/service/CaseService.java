package com.aresa.gov.service;

import com.aresa.gov.common.ApiException;
import com.aresa.gov.common.Principal;
import com.aresa.gov.domain.*;
import com.aresa.gov.dto.GovDtos.*;
import com.aresa.gov.repository.*;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CaseService {
    private final ModerationCaseRepository cases;
    private final AbuseReportRepository reports;
    private final ModerationDecisionRepository decisions;
    private final EnforcementActionRepository actions;
    private final OutboxService outbox;
    private final AuditService audit;

    private static CaseSummary summary(ModerationCase c) {
        return new CaseSummary(c.getId(), c.getTargetType(), c.getTargetId(), c.getStatus(),
                c.getReportCount(), c.getVersion(), c.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public PageResult<CaseSummary> list(Principal p, CaseStatus status, int page, int size) {
        p.require("report.handle");
        Pageable pg = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 20),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<ModerationCase> r = status == null ? cases.findAll(pg) : cases.findByStatus(status, pg);
        return new PageResult<>(r.map(CaseService::summary).getContent(), r.getNumber(), r.getSize(), r.getTotalElements());
    }

    @Transactional(readOnly = true)
    public CaseDetail get(Principal p, UUID id) {
        p.require("report.handle");
        ModerationCase c = cases.findById(id).orElseThrow(() -> ApiException.notFound("Case không tồn tại"));
        List<ReportView> rv = reports.findByCaseId(id).stream()
                .map(r -> new ReportView(r.getReason(), r.getDescription(), r.getStatus(), r.getCreatedAt()))
                .toList();
        return new CaseDetail(summary(c), rv);
    }

    private static boolean compatible(DecisionType d, TargetType t) {
        return switch (d) {
            case DISMISS, WARN -> true;
            case REMOVE_CONTENT -> t == TargetType.POST || t == TargetType.JOB || t == TargetType.MESSAGE;
            case LOCK_ACCOUNT -> t == TargetType.PROFILE;
            case DEACTIVATE_PAGE -> t == TargetType.COMPANY;
        };
    }

    @Transactional
    public DecisionResponse decide(Principal p, UUID caseId, DecideRequest r) {
        p.require("report.handle");

        // Idempotency theo operationId
        Optional<ModerationDecision> prior = decisions.findByOperationId(r.operationId());
        if (prior.isPresent()) {
            ModerationDecision d = prior.get();
            if (!d.getCaseId().equals(caseId)) {
                throw ApiException.conflict("DUPLICATE_OPERATION", "operationId đã dùng cho case khác");
            }
            return response(d);
        }

        ModerationCase c = cases.findById(caseId).orElseThrow(() -> ApiException.notFound("Case không tồn tại"));
        if (c.getStatus() != CaseStatus.OPEN) {
            throw ApiException.conflict("STATE_CONFLICT", "Case đã được xử lý");
        }
        if (c.getVersion() != r.expectedVersion()) {
            throw ApiException.conflict("STATE_CONFLICT", "Case đã thay đổi (version hiện tại " + c.getVersion() + ")");
        }
        if (!compatible(r.decision(), c.getTargetType())) {
            throw ApiException.badRequest("VALIDATION_ERROR",
                    "Quyết định " + r.decision() + " không áp dụng cho đối tượng " + c.getTargetType());
        }
        boolean enforcing = r.decision() != DecisionType.DISMISS;
        if (enforcing && (r.reason() == null || r.reason().isBlank())) {
            throw ApiException.badRequest("VALIDATION_ERROR", "Quyết định xử lý bắt buộc có lý do (tối đa 500 ký tự)");
        }

        ModerationDecision d = new ModerationDecision();
        d.setCaseId(c.getId());
        d.setDecidedBy(p.userId());
        d.setDecision(r.decision());
        d.setReason(r.reason());
        d.setOperationId(r.operationId());
        d = decisions.save(d);

        c.setStatus(CaseStatus.DECIDED);
        c = cases.saveAndFlush(c);      // optimistic lock: hai reviewer cùng version => 1 người thắng

        ReportStatus rs = enforcing ? ReportStatus.RESOLVED : ReportStatus.DISMISSED;
        List<AbuseReport> rl = reports.findByCaseId(c.getId());
        rl.forEach(x -> { x.setStatus(rs); x.setPendingKey(null); });   // giải phóng unique pending
        reports.saveAll(rl);

        EnforcementAction a = null;
        if (enforcing) {
            a = new EnforcementAction();
            a.setDecisionId(d.getId());
            a.setTargetType(c.getTargetType());
            a.setTargetId(c.getTargetId());
            a.setActionType(r.decision());
            a.setStatus(ActionStatus.PENDING);
            a = actions.save(a);
            outbox.append("ModerationActionRequested", a.getId().toString(), a.getVersion(),
                    Map.of("actionId", a.getId().toString(), "decisionId", d.getId().toString(),
                            "targetType", c.getTargetType().name(), "targetId", c.getTargetId(),
                            "actionType", r.decision().name()));
        }
        audit.write(p.userId(), "CASE_DECIDED", "CASE", c.getId().toString(),
                r.decision() + (r.reason() == null ? "" : ": " + r.reason()));
        return new DecisionResponse(d.getId(), c.getId(), d.getDecision(),
                a == null ? null : a.getId(), a == null ? "NONE" : a.getStatus().name(), c.getVersion());
    }

    private DecisionResponse response(ModerationDecision d) {
        ModerationCase c = cases.findById(d.getCaseId()).orElseThrow();
        EnforcementAction a = actions.findByDecisionId(d.getId()).orElse(null);
        return new DecisionResponse(d.getId(), c.getId(), d.getDecision(),
                a == null ? null : a.getId(), a == null ? "NONE" : a.getStatus().name(), c.getVersion());
    }
}
