package com.aresa.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class GetFileStateResponse {
    private String state; // UPLOADING | QUARANTINED | READY | REJECTED | DELETING | DELETED
    private long actualSize;
    private String detectedMime;
    private String reasonCode; // nullable
}
