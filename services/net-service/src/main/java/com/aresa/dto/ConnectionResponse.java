package com.aresa.dto;

import java.time.LocalDateTime;

import com.aresa.entity.Connection;

/** Góc nhìn của người xem: chỉ lộ người kia, không lộ cặp low/high nội bộ. */
public record ConnectionResponse(String id, String userId, LocalDateTime connectedAt) {

    public static ConnectionResponse from(Connection c, String viewerId) {
        String other = viewerId.equals(c.getUserLowId()) ? c.getUserHighId() : c.getUserLowId();
        return new ConnectionResponse(c.getId(), other, c.getCreatedAt());
    }
}
