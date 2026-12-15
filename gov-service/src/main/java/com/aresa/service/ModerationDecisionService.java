package com.aresa.service;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.dto.DecideModerationCaseRequest;
import com.aresa.dto.DecideModerationCaseResponse;
import com.aresa.entity.AbuseReport;
import com.aresa.entity.CaseStatus;
import com.aresa.entity.ModerationAction;
import com.aresa.entity.ModerationCase;
import com.aresa.entity.ModerationDecision;
import com.aresa.entity.OperationLog;
import com.aresa.entity.ReportStatus;
import com.aresa.exception.BadRequestException;
import com.aresa.exception.ConflictException;
import com.aresa.exception.ResourceNotFoundException;
import com.aresa.repository.AbuseReportRepository;
import com.aresa.repository.ModerationCaseRepository;
import com.aresa.repository.ModerationDecisionRepository;

import lombok.RequiredArgsConstructor;

/**
 * CT-GOV.DecideModerationCase (mục 13). action=REMOVE bắt buộc reason
 * 1-500 ký tự. expectedVersion phải khớp ModerationCase.version (JPA
 * optimistic lock) — sai version -> 409 STATE_CONFLICT.
 *
 * Gap: action=REMOVE lẽ ra phải gọi sang FE (owner nội dung) để gỡ bài
 * thật, tương tự cách IAM enforce account. Contract phần đó không nằm
 * trong đoạn CT-GOV được trích — enforcementState=PENDING cho tới khi
 * có luồng gọi FE thật, không tự nhận APPLIED.
 */
@Service
@RequiredArgsConstructor
public class ModerationDecisionService {

    private final ModerationCaseRepository moderationCaseRepository;
    private final ModerationDecisionRepository moderationDecisionRepository;
    private final IdempotencyService idempotencyService;
    private final AbuseReportRepository abuseReportRepository;
    private final EntityManager entityManager;

    @Transactional
    public DecideModerationCaseResponse decide(UUID caseId, DecideModerationCaseRequest request, UUID actor) {
        var context = request.getCommandContext();
        var operationId = UUID.fromString(context.getOperationId()).toString();
        context.setIdempotencyKey(operationId);
        context.setPayloadHash(hash(actor + ":" + caseId + ":" + request.getExpectedVersion() + ":"
                + request.getAction() + ":" + request.getReason()));
        Optional<OperationLog> existingLog = idempotencyService.begin(request.getCommandContext());
        if (existingLog.isPresent()) {
            return replay(existingLog.get());
        }

        ModerationCase moderationCase = moderationCaseRepository.findById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy case: " + caseId));

        abuseReportRepository.lock("case:" + moderationCase.getTargetType() + ":" + moderationCase.getTargetId());
        entityManager.refresh(moderationCase);
        if (moderationCase.getStatus() == CaseStatus.CLOSED) {
            throw new ConflictException("Case đã được xử lý trước đó");
        }

        long expectedVersion = parseVersion(request.getExpectedVersion());
        if (moderationCase.getVersion() != null && moderationCase.getVersion() != expectedVersion) {
            idempotencyService.abort(request.getCommandContext().getOperationId(), "STATE_CONFLICT");
            throw new ConflictException("expectedVersion không khớp, case đã bị đổi bởi request khác");
        }

        ModerationAction action = parseAction(request.getAction());
        if (action == ModerationAction.REMOVE) {
            String reason = request.getReason();
            if (reason == null || reason.isBlank() || reason.length() > 500) {
                idempotencyService.abort(request.getCommandContext().getOperationId(), "VALIDATION_ERROR");
                throw new BadRequestException("reason bắt buộc 1-500 ký tự khi action=REMOVE");
            }
        }

        ModerationDecision decision = new ModerationDecision();
        decision.setModerationCase(moderationCase);
        decision.setDecidedBy(actor);
        decision.setAction(action);
        decision.setReason(request.getReason());
        decision.setOperationId(request.getCommandContext().getOperationId());
        // KEEP không cần enforce gì thêm -> coi như APPLIED ngay; REMOVE chờ FE thực thi thật.
        decision.setEnforcementState(action == ModerationAction.KEEP
                ? com.aresa.entity.EnforcementState.APPLIED
                : com.aresa.entity.EnforcementState.PENDING);

        ModerationDecision saved = moderationDecisionRepository.save(decision);

        moderationCase.setStatus(CaseStatus.CLOSED);
        moderationCase.setClosedAt(OffsetDateTime.now());
        ModerationCase savedCase = moderationCaseRepository.saveAndFlush(moderationCase); // flush: bắt xung đột @Version ngay

        // Đóng các báo cáo của case; nếu không, báo cáo kẹt PENDING mãi và người dùng không báo cáo lại được.
        ReportStatus reportStatus = action == ModerationAction.REMOVE ? ReportStatus.RESOLVED : ReportStatus.DISMISSED;
        for (AbuseReport report : abuseReportRepository.findByModerationCase_Id(savedCase.getId())) {
            report.setStatus(reportStatus);
            abuseReportRepository.save(report);
        }

        idempotencyService.commit(request.getCommandContext().getOperationId(), saved.getId().toString());

        return DecideModerationCaseResponse.builder()
                .decisionId(saved.getId())
                .caseVersion(String.valueOf(savedCase.getVersion()))
                .enforcementState(saved.getEnforcementState().name())
                .build();
    }

    private DecideModerationCaseResponse replay(OperationLog log) {
        if (log.getResourceId() == null) {
            throw new ConflictException("Operation trước đó chưa hoàn tất hoặc đã thất bại (state="
                    + log.getState() + "); hãy tra GetOperationStatus hoặc dùng idempotencyKey mới");
        }
        ModerationDecision decision = moderationDecisionRepository.findById(UUID.fromString(log.getResourceId()))
                .orElseThrow(() -> new ResourceNotFoundException("OperationLog trỏ tới decision không tồn tại"));
        return DecideModerationCaseResponse.builder()
                .decisionId(decision.getId())
                .caseVersion(String.valueOf(decision.getModerationCase().getVersion()))
                .enforcementState(decision.getEnforcementState().name())
                .build();
    }

    private static String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException error) {
            throw new IllegalStateException(error);
        }
    }

    private long parseVersion(String raw) {
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException ex) {
            throw new BadRequestException("expectedVersion phải là số nguyên dạng chuỗi");
        }
    }

    private ModerationAction parseAction(String raw) {
        try {
            return ModerationAction.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("action không hợp lệ, chỉ nhận KEEP hoặc REMOVE");
        }
    }
}
