package com.aresa.core.model;

import java.time.Instant;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Tin nhắn MSG (SFS-MSG-MSG-02). Sequence đơn điệu trong conversation.
 * Dedupe gửi lại bằng unique(conversationId, senderId, clientMessageId).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Message {
    private UUID id;

    private UUID conversationId;

    private UUID senderId;

    private UUID clientMessageId;

    private long sequence;

    private String body;

    private String attachmentRefs;

    @Builder.Default
    private boolean edited = false;

    @Builder.Default
    private boolean recalled = false;

    private Long modeVersion;

    private Instant createdAt;
}
