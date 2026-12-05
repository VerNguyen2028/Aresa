package com.aresa.adapter.inbound.websocket;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class MessagingSocketTickets {
    private final Map<String, Ticket> pending = new HashMap<>();

    public synchronized String issue(UUID accountId, String origin, Instant sessionExpiry) {
        Instant now = Instant.now();
        pending.values().removeIf(ticket -> !ticket.validUntil().isAfter(now));
        if (origin == null || origin.isBlank() || origin.length() > 300) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thiếu địa chỉ web để kết nối tin nhắn.");
        }
        if (pending.size() >= 2048) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Kết nối tin nhắn đang bận.");
        }
        Instant validUntil = now.plusSeconds(30);
        var id = UUID.randomUUID().toString();
        pending.put(id, new Ticket(accountId, origin, validUntil.isBefore(sessionExpiry) ? validUntil : sessionExpiry, sessionExpiry));
        return id;
    }

    synchronized Ticket consume(String id, String origin) {
        var ticket = pending.get(id);
        if (ticket == null || !ticket.origin().equals(origin)) return null;
        pending.remove(id);
        return ticket.validUntil().isAfter(Instant.now()) ? ticket : null;
    }

    record Ticket(UUID accountId, String origin, Instant validUntil, Instant sessionExpiry) {}
}
