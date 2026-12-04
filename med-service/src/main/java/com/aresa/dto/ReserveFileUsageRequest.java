package com.aresa.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ReserveFileUsageRequest {

    @NotBlank(message = "ownerService không được để trống")
    private String ownerService;

    @NotBlank(message = "operationId không được để trống")
    private String operationId;

    @NotBlank(message = "payloadHash không được để trống")
    private String payloadHash;

    @NotNull(message = "file không được để trống")
    @Valid
    private FileRefDto file;

    @NotBlank(message = "purpose không được để trống")
    private String purpose;

    private String proposedResourceId;

    private String grantId;
}
