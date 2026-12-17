package com.aresa.core.model;

import java.time.Instant;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Hội thoại MSG (SFS-MSG-MSG-01). Direct 1-1 dùng cặp participant chuẩn hóa,
 * support-company mang mode BOT/HANDOFF_PENDING/HUMAN/CLOSED + modeVersion chống bot chen lời.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Conversation {
    private UUID id;

    /** DIRECT | SUPPORT | RECRUITING | DIRECTORY */
    @Builder.Default
    private String type = "DIRECT";

    /** BOT | HANDOFF_PENDING | HUMAN | CLOSED (chỉ SUPPORT dùng handoff) */
    @Builder.Default
    private String mode = "HUMAN";

    @Builder.Default
    private long modeVersion = 0L;

    private UUID companyId;

    private UUID applicationId;
    private UUID candidateId;
    private UUID mergedIntoId;

    private String candidateName;
    private String companyName;
    private String jobTitle;
    private UUID initiatorId;
    private String initiatorName;
    private String recipientName;

    private Long version;

    private Instant createdAt;
}
