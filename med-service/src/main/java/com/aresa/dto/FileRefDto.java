package com.aresa.dto;

import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FileRef (mục 2): {fileId, fileVersion, sha256, sizeBytes}. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileRefDto {
    private UUID fileId;
    private UUID fileVersion;
    private String sha256;
    private long sizeBytes;
}
