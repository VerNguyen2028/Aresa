package com.aresa.dto;

import java.util.Map;
import java.util.UUID;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

/** Đổi quyền hiển thị từng trường (SFS-PRO-PRO-11). Ghi nguyên tử toàn map + tăng visibilityVersion. */
@Data
public class VisibilityRequest {
    @NotEmpty
    private Map<String, String> visibility;

    private Long expectedVersion;
}
