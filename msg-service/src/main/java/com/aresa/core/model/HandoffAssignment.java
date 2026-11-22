package com.aresa.core.model;

import java.time.Instant;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Phân công hỗ trợ + claim compare-and-set (SFS-MSG-AI12). Hai admin claim chỉ một thắng. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HandoffAssignment {
    private UUID id;

    private UUID conversationId;

    private UUID assigneeId;

    /** PENDING | ACTIVE | RETURNED */
    @Builder.Default
    private String status = "PENDING";

    private Instant claimedAt;
}
