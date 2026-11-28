package com.aresa.med.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CompleteUploadRequest {

    @NotBlank(message = "clientChecksum không được để trống")
    @Size(max = 64, message = "clientChecksum tối đa 64 ký tự (sha256 hex)")
    private String clientChecksum;

    @NotBlank(message = "idempotencyKey không được để trống")
    private String idempotencyKey;
}
