package com.aresa.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ReleaseFileUsageRequest {

    @NotBlank(message = "releaseOperationId không được để trống")
    private String releaseOperationId;

    @NotBlank(message = "expectedUsageVersion không được để trống")
    private String expectedUsageVersion;

    @NotBlank(message = "removalProofRef không được để trống")
    private String removalProofRef;

    @NotBlank(message = "policyVersion không được để trống")
    private String policyVersion;
}
