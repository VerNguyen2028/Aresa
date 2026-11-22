package com.aresa.core.model;

import java.time.Instant;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Event đã xử lý để dedupe at-least-once (NOT-X01). Nhận lại event không tạo notification thứ hai. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessedEvent {
    private UUID eventId;

    private String eventType;

    private Instant processedAt;
}
