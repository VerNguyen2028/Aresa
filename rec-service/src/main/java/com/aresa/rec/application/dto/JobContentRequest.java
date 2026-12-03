package com.aresa.rec.application.dto;

import com.aresa.rec.domain.model.ReapplyPolicy;
import java.time.Instant;
import java.util.List;
import tools.jackson.databind.JsonNode;

public record JobContentRequest(
        String title,
        String description,
        String requirements,
        String location,
        String employmentType,
        String workMode,
        List<String> skills,
        Instant applicationDeadline,
        ReapplyPolicy reapplyPolicy,
        JsonNode screeningQuestions,
        Long version) {}
