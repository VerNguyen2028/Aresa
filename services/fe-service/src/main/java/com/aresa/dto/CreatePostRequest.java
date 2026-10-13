package com.aresa.dto;

import com.aresa.entity.AudienceType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreatePostRequest(

        @NotBlank
        @Size(max = 5000)
        String body,

        @NotNull
        AudienceType audience,

        boolean draft,

        /** Idempotency key (hoặc dùng header Idempotency-Key): retry cùng key không tạo bài trùng. */
        @Size(max = 128)
        String clientOperationId
) {
}