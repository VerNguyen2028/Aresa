package com.aresa.gov.adapter.in.web.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreateReportRequest {

    // TODO: reporterId nên lấy từ principal đã xác thực (token/phiên), không tin dữ liệu client gửi.
    @NotNull(message = "reporterId không được để trống")
    private UUID reporterId;

    @NotBlank(message = "targetType không được để trống")
    private String targetType; // POST | COMPANY

    @NotNull(message = "targetId không được để trống")
    private UUID targetId;

    @NotBlank(message = "reasonCode không được để trống")
    private String reasonCode;

    private String description;
}
