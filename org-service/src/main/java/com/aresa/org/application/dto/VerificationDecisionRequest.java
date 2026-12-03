package com.aresa.org.application.dto;


public record VerificationDecisionRequest(
        Long companyVersion,
        Long verificationVersion,
        Boolean approved,
        String reason) {}
