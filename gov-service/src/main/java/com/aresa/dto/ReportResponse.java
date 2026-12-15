package com.aresa.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import lombok.Builder;
import lombok.Data;

/**
 * Không expose reporterId ra response public — danh tính người báo cáo
 * không tiết lộ cho tác giả nội dung bị báo cáo.
 */
@Data
@Builder
public class ReportResponse {
    private UUID id;
    private UUID caseId;
    private Long caseVersion;
    private String description;
    private String enforcementState;
    private String decisionAction;
    private String targetType;
    private UUID targetId;
    private String reasonCode;
    private String status;
    private OffsetDateTime createdAt;
}
