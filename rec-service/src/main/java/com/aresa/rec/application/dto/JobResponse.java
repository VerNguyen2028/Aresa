package com.aresa.rec.application.dto;

import com.aresa.rec.domain.model.JobStatus;
import com.aresa.rec.domain.model.ReapplyPolicy;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

public record JobResponse(UUID jobId, UUID companyId, UUID createdByUserId, String title,
        String description, String requirements, String location, String employmentType, String workMode,
        List<String> skills, Instant applicationDeadline, JobStatus status, ReapplyPolicy reapplyPolicy,
        JsonNode screeningQuestions, Instant publishedAt, Instant closedAt, Long version,
        Instant createdAt, Instant updatedAt) {}
