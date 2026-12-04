package com.aresa.dto;

import java.util.UUID;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DecideModerationCaseResponse {
    private UUID decisionId;
    private String caseVersion;     // V dạng chuỗi thập phân, sau khi case chuyển CLOSED
    private String enforcementState; // PENDING | APPLIED | FAILED
}
