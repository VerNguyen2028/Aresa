package com.aresa.dto;

import java.time.OffsetDateTime;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UploadGrantDto {
    private String url;
    private OffsetDateTime expiresAt;
}
