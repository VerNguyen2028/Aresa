package com.aresa.adapter.in.web.dto;

import java.time.LocalDateTime;

import com.aresa.adapter.out.persistence.entity.Connection;

/** Kết nối nhìn từ phía người xem: chỉ lộ id kết nối, người kia và thời điểm kết nối. */
public record ConnectionResponse(String id, String userId, LocalDateTime connectedAt) {

    public static ConnectionResponse from(Connection connection, String viewerId) {
        String other = viewerId.equals(connection.getUserLowId())
                ? connection.getUserHighId() : connection.getUserLowId();
        return new ConnectionResponse(connection.getId(), other, connection.getCreatedAt());
    }
}
