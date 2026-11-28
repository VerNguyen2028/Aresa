package com.aresa.gov.dto;

import com.aresa.gov.domain.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class GovDtos {
    private GovDtos() {}

    public record SubmitReportRequest(
            @NotNull TargetType targetType,
            @NotBlank @Size(max = 64) String targetId,
            @NotNull ReportReason reason,
            @Size(max = 1000) String description,
            @NotBlank @Size(max = 64) String operationId) {}

    public record ReportResponse(UUID reportId, ReportStatus status, Instant createdAt) {
        public static ReportResponse from(AbuseReport r) {
            return new ReportResponse(r.getId(), r.getStatus(), r.getCreatedAt());
        }
    }

    public record CaseSummary(UUID id, TargetType targetType, String targetId, CaseStatus status,
                              int reportCount, long version, Instant createdAt) {}

    /** Cố ý KHÔNG có reporterId: danh tính người báo cáo không lộ cho tác giả/đối tượng. */
    public record ReportView(ReportReason reason, String description, ReportStatus status, Instant createdAt) {}

    public record CaseDetail(CaseSummary summary, List<ReportView> reports) {}

    public record DecideRequest(
            @NotNull DecisionType decision,
            @Size(max = 500) String reason,
            @NotNull Long expectedVersion,
            @NotBlank @Size(max = 64) String operationId) {}

    public record DecisionResponse(UUID decisionId, UUID caseId, DecisionType decision,
                                   UUID actionId, String enforcement, long caseVersion) {}

    public record AckRequest(@NotNull Boolean success, @Size(max = 500) String error) {}

    public record ActionView(UUID id, ActionStatus status, int attempts) {}

    public record ContentCheckRequest(@NotBlank String purpose, String text) {}

    public record ContentCheckResponse(String decision, String policyVersion, String contentHash, List<String> reasonCodes) {}

    public record MetricsResponse(Instant asOf, long reportsPending, long reportsResolved, long reportsDismissed,
                                  long casesOpen, long casesDecided,
                                  long actionsPending, long actionsApplied, long actionsFailed) {}

    public record AuditView(UUID id, String actorId, String action, String resourceType,
                            String resourceId, String detail, Instant createdAt) {}

    public record PageResult<T>(List<T> items, int page, int size, long total) {}
}
