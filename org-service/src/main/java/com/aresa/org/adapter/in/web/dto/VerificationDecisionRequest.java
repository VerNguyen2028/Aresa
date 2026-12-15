package com.aresa.org.adapter.in.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record VerificationDecisionRequest(
        @NotNull @PositiveOrZero Long companyVersion,
        @NotNull @PositiveOrZero Long verificationVersion,
        @NotNull Boolean approved,
        @Size(max = 2000) String reason, UUID reviewedDocumentId) {
    public com.aresa.org.application.dto.VerificationDecisionRequest toInput() {
        return new com.aresa.org.application.dto.VerificationDecisionRequest(
            companyVersion, verificationVersion, approved,
            reason, reviewedDocumentId);
    }
}
