package com.aresa.dto;

import java.util.Map;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RequestExportRequest {

    @NotBlank(message = "format không được để trống")
    private String format; // PDF | XLSX

    private Map<String, String> filters;

    @NotBlank(message = "watermark không được để trống")
    private String watermark;

    @NotBlank(message = "metricDefinitionVersion không được để trống")
    private String metricDefinitionVersion;

    @NotNull(message = "commandContext không được để trống")
    @Valid
    private CommandContextDto commandContext;
}
