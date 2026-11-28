package com.aresa.med.adapter.in.web.dto;

import java.util.UUID;

public record FileRefResponse(UUID fileId, UUID fileVersion, String sha256, long sizeBytes) {
}
