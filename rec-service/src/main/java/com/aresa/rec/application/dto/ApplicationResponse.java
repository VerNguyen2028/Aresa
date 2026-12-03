package com.aresa.rec.application.dto;

import com.aresa.rec.domain.model.ApplicationStatus;
import java.time.Instant;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

public record ApplicationResponse(UUID id, UUID jobId, UUID companyId, UUID applicantId,
        UUID candidateUserId, ApplicationStatus status, JsonNode jobSnapshot, JsonNode answers,
        UUID cvFileId, String cvFileVersion, String cvFileName, String cvMimeType, Long cvSizeBytes,
        boolean shortlisted, UUID shortlistedByUserId, Instant shortlistedAt, Instant submittedAt,
        Instant withdrawnAt, String withdrawReason, Long version, Instant updatedAt) {}
