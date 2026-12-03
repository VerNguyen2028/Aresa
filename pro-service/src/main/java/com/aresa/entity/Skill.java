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

/** Kỹ năng thuộc PRO (SFS-PRO-PRO-07). Tối đa 50 kỹ năng/hồ sơ, tên chuẩn hóa unique trong hồ sơ. */
@Entity
@Table(name = "skills",
        uniqueConstraints = @UniqueConstraint(columnNames = {"account_id", "name_norm"}))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Skill {
    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(length = 255, nullable = false)
    private String name;

    @Column(name = "name_norm", length = 255, nullable = false)
    private String nameNorm;

    @Column(name = "sort_order")
    @Builder.Default
    private int sortOrder = 0;

    @Column(name = "endorse_count")
    @Builder.Default
    private int endorseCount = 0;
}
