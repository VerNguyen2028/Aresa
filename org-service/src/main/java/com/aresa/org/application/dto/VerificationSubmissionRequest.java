package com.aresa.org.application.dto;

import tools.jackson.databind.JsonNode;

public record VerificationSubmissionRequest(
        Long companyVersion,
        String idempotencyKey,
        JsonNode businessInfo,
        JsonNode evidence) {}
