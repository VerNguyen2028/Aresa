package com.aresa.dto;

import com.aresa.entity.AudienceType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateRepostRequest(
        @Size(max = 5000) String body,
        @NotNull AudienceType audience,
        @Size(max = 128) String clientOperationId) {}
