package com.aresa.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CompleteUploadRequest {

    @NotBlank(message = "clientChecksum không được để trống")
    private String clientChecksum;

    @NotBlank(message = "idempotencyKey không được để trống")
    private String idempotencyKey;
}
