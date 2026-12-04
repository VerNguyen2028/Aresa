package com.aresa.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class CreateUploadRequest {

    @NotBlank(message = "purpose không được để trống")
    private String purpose;

    @NotBlank(message = "ownerService không được để trống")
    private String ownerService;

    @NotBlank(message = "resourceContext không được để trống")
    private String resourceContext;

    @NotBlank(message = "claimedMime không được để trống")
    private String claimedMime;

    @NotNull
    @Positive(message = "claimedSize phải > 0")
    private Long claimedSize;
}
