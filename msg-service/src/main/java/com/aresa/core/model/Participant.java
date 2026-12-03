package com.aresa.core.model;

import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Thành viên hội thoại + tùy chọn hộp thư cá nhân (SFS-MSG-MSG-05/06). Archive/mute/unread theo từng participant. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Participant {
    private UUID id;

    private UUID conversationId;

    private UUID accountId;

    @Builder.Default
    private String role = "MEMBER";

    @Builder.Default
    private boolean archived = false;

    @Builder.Default
    private boolean muted = false;

    @Builder.Default
    private boolean unreadReminder = false;

    @Builder.Default
    private long lastReadSeq = 0L;
}
