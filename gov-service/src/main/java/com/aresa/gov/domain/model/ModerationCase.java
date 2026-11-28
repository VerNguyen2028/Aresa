package com.aresa.gov.domain.model;

import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

/** Gom các báo cáo cùng một đối tượng thành một case xử lý (một item của hàng đợi kiểm duyệt). */
public final class ModerationCase {
    private final UUID id;
    private final ReportTargetType targetType;
    private final UUID targetId;
    private final CaseStatus status;
    private final ReportSource source;
    private final String reasonCode;
    private final Long version;
    private final OffsetDateTime openedAt;

    private ModerationCase(UUID id, ReportTargetType targetType, UUID targetId, CaseStatus status,
            ReportSource source, String reasonCode, Long version, OffsetDateTime openedAt) {
        this.id = id;
        this.targetType = Objects.requireNonNull(targetType, "targetType");
        this.targetId = Objects.requireNonNull(targetId, "targetId");
        this.status = Objects.requireNonNull(status, "status");
        this.source = Objects.requireNonNull(source, "source");
        this.reasonCode = reasonCode;
        this.version = version;
        this.openedAt = openedAt;
    }

    /** Mở case mới từ báo cáo của người dùng; reasonCode đại diện lấy từ báo cáo đầu tiên. */
    public static ModerationCase openFor(ReportTargetType targetType, UUID targetId, String reasonCode) {
        return new ModerationCase(null, targetType, targetId, CaseStatus.OPEN, ReportSource.USER_REPORT,
                reasonCode, null, null);
    }

    public static ModerationCase restore(UUID id, ReportTargetType targetType, UUID targetId, CaseStatus status,
            ReportSource source, String reasonCode, Long version, OffsetDateTime openedAt) {
        return new ModerationCase(id, targetType, targetId, status, source, reasonCode, version, openedAt);
    }

    public UUID getId() { return id; }
    public ReportTargetType getTargetType() { return targetType; }
    public UUID getTargetId() { return targetId; }
    public CaseStatus getStatus() { return status; }
    public ReportSource getSource() { return source; }
    public String getReasonCode() { return reasonCode; }
    public Long getVersion() { return version; }
    public OffsetDateTime getOpenedAt() { return openedAt; }
}
