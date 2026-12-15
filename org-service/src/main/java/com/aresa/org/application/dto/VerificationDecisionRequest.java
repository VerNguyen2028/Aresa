package com.aresa.org.application.dto;

import java.util.UUID;


public record VerificationDecisionRequest(
        Long companyVersion,
        Long verificationVersion,
        Boolean approved,
        String reason,
        UUID reviewedDocumentId) {
    public VerificationDecisionRequest(Long companyVersion, Long verificationVersion, Boolean approved, String reason) {
        this(companyVersion, verificationVersion, approved, reason, null);
    }
}
