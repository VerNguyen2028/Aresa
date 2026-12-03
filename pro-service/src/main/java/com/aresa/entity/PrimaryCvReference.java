package com.aresa.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Tham chiếu CV chính duy nhất của hồ sơ (SFS-PRO-PRO-14, arc42 §5.1.2).
 * PRO chỉ giữ reference, byte file do MED sở hữu. Đổi primary không đổi CV đơn cũ của REC.
 */
@Entity
@Table(name = "primary_cv_references")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PrimaryCvReference {
    @Id
    @Column(name = "account_id", nullable = false, updatable = false)
    private UUID accountId;

    @Column(name = "file_id", nullable = false)
    private UUID fileId;

    @Column(name = "file_version", nullable = false)
    private String fileVersion;

    @Column(length = 16)
    @Builder.Default
    private String status = "READY";

    @Version
    private Long version;

    private Instant updatedAt;
}
