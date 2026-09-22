package com.aresa.dto;

import java.util.UUID;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UploadSessionResponse {
    private UUID fileId;
    private String blobKey;
    private long maxSizeBytes;
    private String status;
}
