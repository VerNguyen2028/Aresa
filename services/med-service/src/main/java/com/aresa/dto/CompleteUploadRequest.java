package com.aresa.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class CompleteUploadRequest {

    @NotBlank(message = "checksumSha256 không được để trống")
    private String checksumSha256;

    @NotNull
    @Positive(message = "sizeBytes phải > 0")
    private Long sizeBytes;

    @NotBlank(message = "contentType không được để trống")
    private String contentType;
}
