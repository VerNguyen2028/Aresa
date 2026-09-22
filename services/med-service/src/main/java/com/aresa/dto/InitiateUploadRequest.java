package com.aresa.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class InitiateUploadRequest {

    @NotNull(message = "uploaderId không được để trống")
    private UUID uploaderId;

    @NotBlank(message = "purpose không được để trống")
    private String purpose; // CV | PROFILE_PHOTO | COMPANY_LOGO | FEATURED | CHATBOT_DOC

    @NotBlank(message = "declaredMime không được để trống")
    private String declaredMime;

    @NotNull
    @Positive(message = "declaredSizeBytes phải > 0")
    private Long declaredSizeBytes;
}
