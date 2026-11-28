package com.aresa.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AbortFileUsageRequest {

    @NotBlank(message = "ownerService không được để trống")
    private String ownerService;

    @NotBlank(message = "operationId không được để trống")
    private String operationId;

    @NotBlank(message = "purpose không được để trống")
    private String purpose;

    @NotBlank(message = "payloadHash không được để trống")
    private String payloadHash;

    @NotBlank(message = "ownerOperationVersion không được để trống")
    private String ownerOperationVersion;

    @NotBlank(message = "abortProofRef không được để trống")
    private String abortProofRef;
}
