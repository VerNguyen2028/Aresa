package com.aresa.adapter.inbound.http;

import java.util.Map;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.aresa.common.ApiResponse;
import com.aresa.core.model.Notification;
import com.aresa.core.port.in.NotificationUseCase;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

/** API nội bộ cho IAM/domain gọi sang NOT (không chờ trong transaction nghiệp vụ). */
@RestController
@RequestMapping("/internal/notifications")
@RequiredArgsConstructor
@Tag(name = "Notification internal", description = "API nội bộ NOT")
public class InternalNotificationController {

    private final NotificationUseCase service;

    /** Nhận lệnh gửi cảnh báo bảo mật từ IAM, queue ưu tiên (NOT-X01). */
    @PostMapping("/security-deliveries")
    @Operation(summary = "Security delivery: nhận eventId + địa chỉ cũ/mới từ IAM, không rollback credential khi lỗi gửi")
    public ResponseEntity<ApiResponse<Notification>> security(@RequestBody Map<String, Object> body) {
        UUID eventId = UUID.fromString(body.get("eventId").toString());
        UUID recipientId = UUID.fromString(body.get("recipientId").toString());
        String channel = String.valueOf(body.getOrDefault("channel", "EMAIL"));
        String title = String.valueOf(body.getOrDefault("title", "Canh bao bao mat"));
        Notification n = service.ingest(eventId, "AccountSecurityChanged", recipientId,
                channel, "v1", "security", null, title);
        return ResponseEntity.ok(ApiResponse.ok(n));
    }

    /** Nhận event nghiệp vụ chung từ các owner qua broker/gateway nội bộ (NOT-X01). */
    @PostMapping("/ingest")
    @Operation(summary = "Ingest event: dedupe eventId, loại event bị cấm, lưu inbox rồi worker gửi dần")
    public ResponseEntity<ApiResponse<Notification>> ingest(@RequestBody Map<String, Object> body) {
        UUID eventId = UUID.fromString(body.get("eventId").toString());
        String eventType = String.valueOf(body.getOrDefault("eventType", "Generic"));
        UUID recipientId = UUID.fromString(body.get("recipientId").toString());
        String channel = String.valueOf(body.getOrDefault("channel", "INAPP"));
        String title = String.valueOf(body.getOrDefault("title", ""));
        Notification n = service.ingest(eventId, eventType, recipientId, channel, "v1", eventType, null, title);
        return ResponseEntity.ok(ApiResponse.ok(n));
    }
}
