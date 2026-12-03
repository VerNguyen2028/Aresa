package com.aresa.core.model;

import java.time.Instant;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Tham chiếu CV chính duy nhất của hồ sơ (SFS-PRO-PRO-14, arc42 §5.1.2).
 * PRO chỉ giữ reference, byte file do MED sở hữu. Đổi primary không đổi CV đơn cũ của REC.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PrimaryCvReference {
    private UUID accountId;

    private UUID fileId;

    private String fileVersion;

    @Builder.Default
    private String status = "READY";

    private Long version;

    private Instant updatedAt;
}
