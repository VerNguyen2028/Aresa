package com.aresa.org.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record VerificationDecisionRequest(
        @NotNull @PositiveOrZero Long companyVersion,
        @NotNull @PositiveOrZero Long verificationVersion,
        @NotNull Boolean approved,
        @Size(max = 2000) String reason) {}
