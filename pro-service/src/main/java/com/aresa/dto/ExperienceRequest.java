package com.aresa.dto;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Tạo/sửa kinh nghiệm (SFS-PRO-PRO-05). Một mục gắn tối đa 1 organizationId. */
@Data
public class ExperienceRequest {
    @NotBlank
    @Size(max = 255)
    private String title;

    @Size(max = 255)
    private String companyText;

    private UUID organizationId;
    private LocalDate startDate;
    private LocalDate endDate;
    private boolean current;

    @Size(max = 2000)
    private String description;
}
