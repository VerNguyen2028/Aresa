package com.aresa.core.model;

import java.time.LocalDate;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Trạng thái sẵn sàng tìm việc (SFS-PRO-PRO-15). Lương chỉ nội bộ recruiter, không public. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JobSeekingPreference {
    private UUID accountId;

    @Builder.Default
    private boolean enabled = false;

    private String desiredRole;

    private String expectedSalary;

    private String location;

    private String workMode;

    private LocalDate availableFrom;

    /** RECRUITERS | PUBLIC | HIDDEN */
    @Builder.Default
    private String audience = "RECRUITERS";
}
