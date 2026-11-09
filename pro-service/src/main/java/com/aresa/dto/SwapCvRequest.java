package com.aresa.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** Đổi CV chính (SFS-PRO-PRO-14). fileId phải READY tại MED, swap atomic theo version. */
@Data
public class SwapCvRequest {
    @NotNull
    private UUID fileId;

    @NotNull
    private String fileVersion;

    private Long expectedVersion;
}
