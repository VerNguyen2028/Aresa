package com.aresa.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class FinalizeFileUsageRequest {

    @NotBlank(message = "ownerService không được để trống")
    private String ownerService;

    @NotBlank(message = "operationId không được để trống")
    private String operationId;

    @NotBlank(message = "reservationId không được để trống")
    private String reservationId;

    @NotBlank(message = "resourceId không được để trống")
    private String resourceId;

    @NotBlank(message = "ownerOperationVersion không được để trống")
    private String ownerOperationVersion;

    @NotBlank(message = "commitProofRef không được để trống")
    private String commitProofRef;
}
