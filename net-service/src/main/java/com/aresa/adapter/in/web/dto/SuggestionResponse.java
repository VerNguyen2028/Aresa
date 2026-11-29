package com.aresa.adapter.in.web.dto;

/** Gợi ý kết nối. Chỉ lộ id và lý do chung, không lộ dữ liệu hồ sơ hay số liệu riêng tư. */
public record SuggestionResponse(String userId, String reason) {
}
