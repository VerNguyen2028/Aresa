package com.aresa.rec.adapter.in.web.dto;

import jakarta.validation.constraints.*;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

public record ApplyRequest(@NotNull JsonNode answers, UUID cvFileId,
        @Size(max = 128) String cvFileVersion,
        @Size(max = 255) String cvFileName,
        @Size(max = 100) String cvMimeType,
        @Positive @Max(20971520) Long cvSizeBytes) {
    public com.aresa.rec.application.dto.ApplyRequest toInput() {
        return new com.aresa.rec.application.dto.ApplyRequest(
            answers, cvFileId, cvFileVersion,
            cvFileName, cvMimeType, cvSizeBytes);
    }
}
