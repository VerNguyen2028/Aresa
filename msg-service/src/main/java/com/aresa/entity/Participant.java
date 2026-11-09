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

/** Thành viên hội thoại + tùy chọn hộp thư cá nhân (SFS-MSG-MSG-05/06). Archive/mute/unread theo từng participant. */
@Entity
@Table(name = "participants",
        uniqueConstraints = @UniqueConstraint(columnNames = {"conversation_id", "account_id"}))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Participant {
    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "conversation_id", nullable = false)
    private UUID conversationId;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(length = 16)
    @Builder.Default
    private String role = "MEMBER";

    @Builder.Default
    private boolean archived = false;

    @Builder.Default
    private boolean muted = false;

    @Column(name = "unread_reminder")
    @Builder.Default
    private boolean unreadReminder = false;

    @Column(name = "last_read_seq")
    @Builder.Default
    private long lastReadSeq = 0L;
}
