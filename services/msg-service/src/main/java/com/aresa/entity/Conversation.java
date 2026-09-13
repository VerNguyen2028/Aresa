package com.aresa.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Hội thoại MSG (SFS-MSG-MSG-01). Direct 1-1 dùng cặp participant chuẩn hóa,
 * support-company mang mode BOT/HANDOFF_PENDING/HUMAN/CLOSED + modeVersion chống bot chen lời.
 */
@Entity
@Table(name = "conversations")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Conversation {
    @Id
    @GeneratedValue
    private UUID id;

    /** DIRECT | SUPPORT */
    @Column(length = 16, nullable = false)
    @Builder.Default
    private String type = "DIRECT";

    /** BOT | HANDOFF_PENDING | HUMAN | CLOSED (chỉ SUPPORT dùng handoff) */
    @Column(length = 16)
    @Builder.Default
    private String mode = "HUMAN";

    @Column(name = "mode_version")
    @Builder.Default
    private long modeVersion = 0L;

    @Column(name = "company_id")
    private UUID companyId;

    @Column(name = "application_id")
    private UUID applicationId;

    @Version
    private Long version;

    private Instant createdAt;
}
