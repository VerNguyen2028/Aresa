package com.aresa.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ExportStatusResponse {
    private UUID exportId;
    private String state; // QUEUED | RUNNING | SUCCEEDED | FAILED
    private UUID usageId;
    private OffsetDateTime createdAt;
}
