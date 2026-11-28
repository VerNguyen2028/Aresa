package com.aresa.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RequestAccountEnforcementRequest {

    @NotBlank(message = "expectedVersion không được để trống")
    private String expectedVersion;

    @NotBlank(message = "action không được để trống")
    private String action; // LOCK | UNLOCK

    /** Bắt buộc 1-500 ký tự khi action=LOCK. */
    private String reason;

    @NotNull(message = "commandContext không được để trống")
    @Valid
    private CommandContextDto commandContext;
}
