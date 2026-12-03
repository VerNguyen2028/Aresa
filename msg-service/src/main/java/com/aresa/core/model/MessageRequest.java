package com.aresa.core.model;

import java.time.Instant;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Yêu cầu nhắn tin khi chưa được nhắn trực tiếp (SFS-MSG-MSG-07/09). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageRequest {
    private UUID id;

    private UUID fromId;

    private UUID toId;

    private String intro;

    /** PENDING | ACCEPTED | REJECTED | WITHDRAWN */
    @Builder.Default
    private String status = "PENDING";

    private Instant createdAt;
}
