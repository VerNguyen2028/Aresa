package com.aresa.rec.application.dto;

import java.util.UUID;
import tools.jackson.databind.JsonNode;

public record ApplyRequest(JsonNode answers, UUID cvFileId,
        String cvFileVersion,
        String cvFileName,
        String cvMimeType,
        Long cvSizeBytes) {}
