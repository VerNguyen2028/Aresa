package com.aresa.entity;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Học vấn thuộc PRO (SFS-PRO-PRO-06). */
@Entity
@Table(name = "education",
        uniqueConstraints = @UniqueConstraint(columnNames = {"account_id", "school_text", "degree"}))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Education {
    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "school_text", length = 255)
    private String schoolText;

    @Column(name = "organization_id")
    private UUID organizationId;

    @Column(length = 255)
    private String degree;

    @Column(length = 255)
    private String major;

    @Column(name = "start_year")
    private Integer startYear;

    @Column(name = "end_year")
    private Integer endYear;

    @Column(length = 3000)
    private String description;
}
