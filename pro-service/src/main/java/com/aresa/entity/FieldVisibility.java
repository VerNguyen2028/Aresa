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

/** Quyền hiển thị từng trường hồ sơ (SFS-PRO-PRO-11). PUBLIC | CONNECTIONS | SELF. */
@Entity
@Table(name = "field_visibility",
        uniqueConstraints = @UniqueConstraint(columnNames = {"account_id", "field_name"}))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FieldVisibility {
    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "field_name", length = 64, nullable = false)
    private String fieldName;

    /** PUBLIC | CONNECTIONS | SELF */
    @Column(length = 16, nullable = false)
    private String level;

    @Column(name = "visibility_version")
    @Builder.Default
    private long visibilityVersion = 1L;
}
