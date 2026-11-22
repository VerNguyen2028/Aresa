package com.aresa.org.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.JsonNode;

public record VerificationSubmissionRequest(
        @NotNull @PositiveOrZero Long companyVersion,
        @NotBlank @Size(max = 128) String idempotencyKey,
        @NotNull JsonNode businessInfo,
        @NotNull JsonNode evidence) {}
