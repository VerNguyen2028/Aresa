package com.aresa.adapter.inbound.websocket;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class MessagingSocketTicketsTests {
    private final MessagingSocketTickets tickets = new MessagingSocketTickets();
    private final String origin = "http://127.0.0.1:3000";

    @Test
    void ticketIsBoundToOriginAndCanOnlyBeConsumedOnce() {
        var account = UUID.randomUUID();
        String ticket = tickets.issue(account, origin, Instant.now().plusSeconds(600));
        assertThat(tickets.consume(ticket, "http://127.0.0.1:4000")).isNull();
        assertThat(tickets.consume(ticket, origin).accountId()).isEqualTo(account);
        assertThat(tickets.consume(ticket, origin)).isNull();
    }

    @Test
    void anExpiredSessionCannotOpenASocket() {
        String ticket = tickets.issue(UUID.randomUUID(), origin, Instant.now().minusSeconds(1));
        assertThat(tickets.consume(ticket, origin)).isNull();
    }
}
