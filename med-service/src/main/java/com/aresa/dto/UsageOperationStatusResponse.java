package com.aresa.dto;

import java.util.UUID;

import lombok.Builder;
import lombok.Data;

/** CT-MED.GetOperationStatus (mục 7) — khác OperationStatusResponse của GOV (mục 2). */
@Data
@Builder
public class UsageOperationStatusResponse {
    private String state; // RESERVED | COMMITTED | ABORTED | RELEASED | UNKNOWN | NOT_FOUND
    private UUID fileVersion;
    private UUID usageId;
    private String usageVersion;
}
