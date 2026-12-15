package com.aresa.org.application.dto;

import tools.jackson.databind.JsonNode;

public record VerificationSubmissionRequest(
        Long companyVersion,
        String idempotencyKey,
        JsonNode businessInfo,
        JsonNode evidence, VerificationDocument document) {
    public VerificationSubmissionRequest(Long version, String key, JsonNode businessInfo, JsonNode evidence) {
        this(version, key, businessInfo, evidence, null);
    }
}
