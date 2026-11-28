package com.aresa.dto;

import java.util.UUID;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CreateUploadResponse {
    private UUID uploadId;
    private UUID fileId;
    private UploadGrantDto uploadGrant;
    private String state; // UPLOADING
}
