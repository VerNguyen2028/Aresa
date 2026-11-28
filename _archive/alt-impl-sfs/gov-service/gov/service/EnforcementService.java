package com.aresa.gov.service;

import com.aresa.gov.common.ApiException;
import com.aresa.gov.common.InternalAuth;
import com.aresa.gov.common.Principal;
import com.aresa.gov.domain.ActionStatus;
import com.aresa.gov.domain.EnforcementAction;
import com.aresa.gov.dto.GovDtos.AckRequest;
import com.aresa.gov.dto.GovDtos.ActionView;
import com.aresa.gov.repository.EnforcementActionRepository;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EnforcementService {
    private final EnforcementActionRepository actions;
    private final InternalAuth internalAuth;
    private final OutboxService outbox;
    private final AuditService audit;

    private static ActionView view(EnforcementAction a) {
        return new ActionView(a.getId(), a.getStatus(), a.getAttempts());
    }

    /** Owner (IAM/FE/ORG...) gọi sau khi thi hành. Chỉ APPLIED khi owner ACK thành công. */
    @Transactional
    public ActionView ack(String callerService, UUID id, AckRequest r) {
        internalAuth.require(callerService);
        EnforcementAction a = actions.findById(id).orElseThrow(() -> ApiException.notFound("Action không tồn tại"));
        boolean success = Boolean.TRUE.equals(r.success());
        if (a.getStatus() == ActionStatus.APPLIED) {
            if (success) return view(a);                       // ACK lặp: no-op
            throw ApiException.conflict("STATE_CONFLICT", "Action đã APPLIED, không thể chuyển FAILED");
        }
        a.setAttempts(a.getAttempts() + 1);
        a.setStatus(success ? ActionStatus.APPLIED : ActionStatus.FAILED);
        String err = r.error();
        a.setLastError(success || err == null ? null : err.substring(0, Math.min(err.length(), 500)));
        a = actions.saveAndFlush(a);
        outbox.append(success ? "ModerationActionApplied" : "ModerationActionFailed", a.getId().toString(), a.getVersion(),
                Map.of("actionId", a.getId().toString()));
        audit.write("service:" + callerService, success ? "ACTION_APPLIED" : "ACTION_FAILED", "ACTION", a.getId().toString(), a.getLastError());
        return view(a);
    }

    @Transactional
    public ActionView retry(Principal p, UUID id) {
        p.require("report.handle");
        EnforcementAction a = actions.findById(id).orElseThrow(() -> ApiException.notFound("Action không tồn tại"));
        if (a.getStatus() != ActionStatus.FAILED) {
            throw ApiException.conflict("STATE_CONFLICT", "Chỉ retry được action ở trạng thái FAILED");
        }
        a.setStatus(ActionStatus.PENDING);
        a = actions.saveAndFlush(a);
        outbox.append("ModerationActionRequested", a.getId().toString(), a.getVersion(),
                Map.of("actionId", a.getId().toString(), "decisionId", a.getDecisionId().toString(),
                        "targetType", a.getTargetType().name(), "targetId", a.getTargetId(),
                        "actionType", a.getActionType().name()));
        audit.write(p.userId(), "ACTION_RETRY", "ACTION", a.getId().toString(), null);
        return view(a);
    }
}
