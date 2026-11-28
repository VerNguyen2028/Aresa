package com.aresa.gov.service;

import com.aresa.gov.common.ApiException;
import com.aresa.gov.common.Principal;
import com.aresa.gov.domain.*;
import com.aresa.gov.dto.GovDtos.SubmitReportRequest;
import com.aresa.gov.repository.AbuseReportRepository;
import com.aresa.gov.repository.ModerationCaseRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReportService {
    /** UC-ORG04: tối đa 3 báo cáo/người/trang/24h. */
    private static final int COMPANY_REPORT_LIMIT = 3;

    private final AbuseReportRepository reports;
    private final ModerationCaseRepository cases;
    private final TargetVerifier verifier;
    private final OutboxService outbox;

    public record SubmitResult(AbuseReport report, boolean created) {}

    @Transactional
    public SubmitResult submit(Principal p, SubmitReportRequest r) {
        // 1) Idempotency theo (reporter, operationId)
        Optional<AbuseReport> same = reports.findByReporterIdAndOperationId(p.userId(), r.operationId());
        if (same.isPresent()) {
            AbuseReport e = same.get();
            if (e.getTargetType() != r.targetType() || !e.getTargetId().equals(r.targetId())) {
                throw ApiException.conflict("DUPLICATE_OPERATION", "operationId đã dùng cho yêu cầu khác");
            }
            return new SubmitResult(e, false);
        }

        // 2) Validate (FE17-A1: lý do Khác bắt buộc mô tả)
        if (r.reason() == ReportReason.OTHER && (r.description() == null || r.description().isBlank())) {
            throw ApiException.badRequest("VALIDATION_ERROR", "Lý do 'Khác' phải có mô tả cụ thể");
        }
        if (!verifier.canReport(r.targetType(), r.targetId(), p.userId())) {
            throw ApiException.notFound("Đối tượng không tồn tại hoặc không khả dụng");
        }

        // 3) Tuần tự hóa theo (reporter, target)
        reports.lock("report:" + p.userId() + ":" + r.targetType() + ":" + r.targetId());

        String pendingKey = p.userId() + "|" + r.targetType() + "|" + r.targetId();
        Optional<AbuseReport> pending = reports.findByPendingKey(pendingKey);
        if (pending.isPresent()) {            // BR-FE-17: chỉ 1 báo cáo đang chờ -> trả lại báo cáo cũ
            return new SubmitResult(pending.get(), false);
        }

        if (r.targetType() == TargetType.COMPANY) {
            long n = reports.countByReporterIdAndTargetTypeAndTargetIdAndCreatedAtAfter(
                    p.userId(), r.targetType(), r.targetId(), Instant.now().minus(24, ChronoUnit.HOURS));
            if (n >= COMPANY_REPORT_LIMIT) {
                throw ApiException.tooMany("Đã đạt giới hạn 3 báo cáo cho trang này trong 24 giờ");
            }
        }

        // 4) Gắn vào case đang mở của đối tượng (hoặc tạo mới)
        reports.lock("case:" + r.targetType() + ":" + r.targetId());
        ModerationCase c = cases.findFirstByTargetTypeAndTargetIdAndStatus(r.targetType(), r.targetId(), CaseStatus.OPEN)
                .orElse(null);
        if (c == null) {
            c = new ModerationCase();
            c.setTargetType(r.targetType());
            c.setTargetId(r.targetId());
            c.setStatus(CaseStatus.OPEN);
        }
        c.setReportCount(c.getReportCount() + 1);
        c = cases.saveAndFlush(c);

        AbuseReport a = new AbuseReport();
        a.setReporterId(p.userId());
        a.setTargetType(r.targetType());
        a.setTargetId(r.targetId());
        a.setReason(r.reason());
        a.setDescription(r.description());
        a.setStatus(ReportStatus.PENDING);
        a.setPendingKey(pendingKey);
        a.setOperationId(r.operationId());
        a.setCaseId(c.getId());
        a = reports.save(a);

        // Payload tối thiểu, KHÔNG chứa reporterId.
        outbox.append("ReportSubmitted", a.getId().toString(), 1,
                Map.of("reportId", a.getId().toString(), "caseId", c.getId().toString(),
                        "targetType", a.getTargetType().name(), "targetId", a.getTargetId(),
                        "reason", a.getReason().name()));
        return new SubmitResult(a, true);
    }
}
