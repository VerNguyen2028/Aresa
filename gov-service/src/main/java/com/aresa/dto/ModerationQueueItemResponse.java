package com.aresa.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import lombok.Builder;
import lombok.Data;

/** Item của CT-GOV.ListModerationQueue. */
@Data
@Builder
public class ModerationQueueItemResponse {
    private UUID caseId;
    private String targetRef;       // vd "POST:<targetId>" / "COMPANY:<targetId>"
    private String reporterSafeRef; // có thể null
    private String reasonCode;
    private String source;          // USER_REPORT | AI_FLAG
    private OffsetDateTime createdAt;
    private String version;         // V dạng chuỗi thập phân
}
