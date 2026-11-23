package com.aresa.domain;

import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Inbox dedupe at-least-once: nhận lại cùng eventId không xử lý lần hai. */
@Getter
@Setter
@NoArgsConstructor
public class ProcessedEvent {
    private String eventId;
    private String eventType;
    private Instant processedAt;
}
