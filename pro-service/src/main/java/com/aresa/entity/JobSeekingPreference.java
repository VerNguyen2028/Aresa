package com.aresa.entity;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Trạng thái sẵn sàng tìm việc (SFS-PRO-PRO-15). Lương chỉ nội bộ recruiter, không public. */
@Entity
@Table(name = "job_seeking_preferences")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JobSeekingPreference {
    @Id
    @Column(name = "account_id", nullable = false, updatable = false)
    private UUID accountId;

    @Builder.Default
    private boolean enabled = false;

    @Column(name = "desired_role", length = 255)
    private String desiredRole;

    @Column(name = "expected_salary", length = 64)
    private String expectedSalary;

    @Column(length = 255)
    private String location;

    @Column(name = "work_mode", length = 32)
    private String workMode;

    @Column(name = "available_from")
    private LocalDate availableFrom;

    /** RECRUITERS | PUBLIC | HIDDEN */
    @Column(length = 16)
    @Builder.Default
    private String audience = "RECRUITERS";
}
