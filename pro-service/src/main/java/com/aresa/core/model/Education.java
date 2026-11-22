package com.aresa.core.model;

import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Học vấn thuộc PRO (SFS-PRO-PRO-06). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Education {
    private UUID id;

    private UUID accountId;

    private String schoolText;

    private UUID organizationId;

    private String degree;

    private String major;

    private Integer startYear;

    private Integer endYear;

    private String description;
}
