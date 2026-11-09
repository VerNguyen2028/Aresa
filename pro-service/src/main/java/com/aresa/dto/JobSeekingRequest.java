package com.aresa.dto;

import java.time.LocalDate;

import lombok.Data;

/** Trạng thái tìm việc (SFS-PRO-PRO-15). Lương chỉ recruiter, không public. */
@Data
public class JobSeekingRequest {
    private boolean enabled;
    private String desiredRole;
    private String expectedSalary;
    private String location;
    private String workMode;
    private LocalDate availableFrom;
    private String audience;
}
