package com.aresa.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class FileStatusResponse {
    private UUID fileId;
    private String status;
    private UUID currentVersionId;
    private String rejectionReason;
    private OffsetDateTime updatedAt;
}
