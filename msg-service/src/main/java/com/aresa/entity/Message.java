package com.aresa.entity;

import java.time.Instant;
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

/**
 * Tin nhắn MSG (SFS-MSG-MSG-02). Sequence đơn điệu trong conversation.
 * Dedupe gửi lại bằng unique(conversationId, senderId, clientMessageId).
 */
@Entity
@Table(name = "messages",
        uniqueConstraints = @UniqueConstraint(columnNames = {"conversation_id", "sender_id", "client_message_id"}))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Message {
    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "conversation_id", nullable = false)
    private UUID conversationId;

    @Column(name = "sender_id", nullable = false)
    private UUID senderId;

    @Column(name = "client_message_id", nullable = false)
    private UUID clientMessageId;

    @Column(nullable = false)
    private long sequence;

    @Column(length = 4000)
    private String body;

    @Column(name = "attachment_refs", length = 2048)
    private String attachmentRefs;

    @Builder.Default
    private boolean edited = false;

    @Builder.Default
    private boolean recalled = false;

    @Column(name = "mode_version")
    private Long modeVersion;

    private Instant createdAt;
}
