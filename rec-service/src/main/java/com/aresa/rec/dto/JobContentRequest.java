package com.aresa.rec.dto;

import com.aresa.rec.model.ReapplyPolicy;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import tools.jackson.databind.JsonNode;

public record JobContentRequest(
        @NotBlank @Size(max = 300) String title,
        @Size(max = 50000) String description,
        @Size(max = 50000) String requirements,
        @Size(max = 200) String location,
        @Size(max = 80) String employmentType,
        @Size(max = 80) String workMode,
        @NotNull @Size(max = 64) List<@NotBlank @Size(max = 120) String> skills,
        @NotNull @Future Instant applicationDeadline,
        ReapplyPolicy reapplyPolicy,
        @NotNull JsonNode screeningQuestions,
        @PositiveOrZero Long version) {}
