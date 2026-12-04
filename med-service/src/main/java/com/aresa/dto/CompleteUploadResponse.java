package com.aresa.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CompleteUploadResponse {
    private FileRefDto file;
    private String state; // QUARANTINED | READY | REJECTED
}
