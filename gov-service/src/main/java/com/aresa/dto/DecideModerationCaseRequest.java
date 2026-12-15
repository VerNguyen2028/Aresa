package com.aresa.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class DecideModerationCaseRequest {

    @NotBlank(message = "expectedVersion không được để trống")
    private String expectedVersion;

    @NotBlank(message = "action không được để trống")
    private String action; // KEEP | REMOVE | REMOVE_NOW

    /** Bắt buộc 1-500 ký tự khi action=REMOVE — validate ở service, không ở đây vì tùy action. */
    @jakarta.validation.constraints.Size(max = 500)
    private String reason;

    @NotNull(message = "commandContext không được để trống")
    @Valid
    private CommandContextDto commandContext;
}
