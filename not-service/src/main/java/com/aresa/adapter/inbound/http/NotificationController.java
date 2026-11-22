package com.aresa.adapter.inbound.http;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.aresa.common.ApiResponse;
import com.aresa.core.model.ChannelPreference;
import com.aresa.core.model.DeliveryAttempt;
import com.aresa.core.model.Notification;
import com.aresa.core.port.in.NotificationUseCase;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

/**
 * Inbox + preference + retry của NOT.
 * Nghiệp vụ chính: inbox per-user, security alert không tắt, retry giữ eventId gốc.
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Notification", description = "Inbox và cấu hình kênh NOT")
public class NotificationController {

    private final NotificationUseCase service;

    /** Inbox trong ứng dụng của chính mình (NOT-X03). Resource xóa trả unavailable khi mở link. */
    @GetMapping("/me/notifications")
    @Operation(summary = "Xem inbox: chỉ của mình, deep-link do owner kiểm quyền lại")
    public ResponseEntity<ApiResponse<List<Notification>>> inbox(
            @RequestHeader("X-Account-Id") UUID ownerId) {
        return ResponseEntity.ok(ApiResponse.ok(service.inbox(ownerId)));
    }

    /** Đánh dấu đã đọc, user khác bị chặn (NOT-X03). */
    @PatchMapping("/me/notifications/{id}/read")
    @Operation(summary = "Đánh dấu đã đọc: chỉ chủ inbox, gọi lại no-op")
    public ResponseEntity<ApiResponse<Notification>> read(
            @RequestHeader("X-Account-Id") UUID ownerId, @PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(service.markRead(ownerId, id)));
    }

    /** Đổi cấu hình kênh theo nhóm đã duyệt (NOT-X03). */
    @PutMapping("/me/notification-preferences")
    @Operation(summary = "Đổi preference kênh: nhóm security bắt buộc không cho tắt")
    public ResponseEntity<ApiResponse<ChannelPreference>> preference(
            @RequestHeader("X-Account-Id") UUID ownerId, @RequestBody Map<String, Object> body) {
        String group = String.valueOf(body.getOrDefault("group", ""));
        boolean enabled = Boolean.parseBoolean(String.valueOf(body.getOrDefault("enabled", "true")));
        return ResponseEntity.ok(ApiResponse.ok(service.updatePreference(ownerId, group, enabled)));
    }

    /** Xem preference hiện tại (NOT-X03). */
    @GetMapping("/me/notification-preferences")
    @Operation(summary = "Xem preference kênh của mình")
    public ResponseEntity<ApiResponse<List<ChannelPreference>>> listPreferences(
            @RequestHeader("X-Account-Id") UUID ownerId) {
        return ResponseEntity.ok(ApiResponse.ok(service.listPreferences(ownerId)));
    }

    /** Gửi lại delivery lỗi, quá 5 lần vào DLQ (NOT-X02). */
    @PostMapping("/notifications/{id}/retry")
    @Operation(summary = "Retry delivery: giữ eventId gốc, OTP hết hạn không gửi như mã mới")
    public ResponseEntity<ApiResponse<DeliveryAttempt>> retry(@PathVariable UUID id) {
        // Sử dụng POST nhưng route khai báo thiếu annotation import? Bổ sung mapping thủ công:
        return ResponseEntity.ok(ApiResponse.ok(service.retry(id)));
    }
}
