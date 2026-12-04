package com.aresa.adapter.in.web.dto;

import java.time.LocalDateTime;

/** Kết nối nhìn từ phía người xem: chỉ lộ id kết nối, người kia và thời điểm kết nối. */
public record ConnectionResponse(String id, String userId, LocalDateTime connectedAt) {
}
