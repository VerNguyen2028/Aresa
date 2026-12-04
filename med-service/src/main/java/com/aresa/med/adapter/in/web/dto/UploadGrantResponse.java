package com.aresa.med.adapter.in.web.dto;

import java.time.OffsetDateTime;

public record UploadGrantResponse(String url, OffsetDateTime expiresAt) {
}
