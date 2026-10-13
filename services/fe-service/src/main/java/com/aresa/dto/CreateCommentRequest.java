package com.aresa.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCommentRequest(

        @NotBlank
        @Size(max = 2000)
        String body,

        String parentId,

        @Size(max = 128)
        String clientOperationId
) {
}