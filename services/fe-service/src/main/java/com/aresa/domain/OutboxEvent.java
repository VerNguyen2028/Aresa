package com.aresa.domain;

import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class OutboxEvent {
    private String id;
    private String routingKey;
    private String envelope;
    private Instant occurredAt;
    private Instant leaseUntil;
    private Instant sentAt;
    private int attempts;
}
