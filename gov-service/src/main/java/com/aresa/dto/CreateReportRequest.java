package com.aresa.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateReportRequest {

    private UUID reporterId;

    @NotBlank(message = "targetType không được để trống")
    private String targetType; // POST | COMPANY

    @NotNull(message = "targetId không được để trống")
    private UUID targetId;

    @NotBlank(message = "reasonCode không được để trống")
    @Size(max = 64)
    private String reasonCode;

    @Size(max = 2000)
    private String description;
}
