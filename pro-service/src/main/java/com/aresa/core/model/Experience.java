package com.aresa.core.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Kinh nghiệm làm việc thuộc PRO (SFS-PRO-PRO-05). Một mục gắn tối đa 1 organizationId. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Experience {
    private UUID id;

    private UUID accountId;

    private String title;

    private String companyText;

    private UUID organizationId;

    private LocalDate startDate;

    private LocalDate endDate;

    @Builder.Default
    private boolean current = false;

    private String description;

    private Instant createdAt;
}
