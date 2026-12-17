package com.aresa.adapter.inbound.http;

import com.aresa.common.ApiResponse;
import com.aresa.core.model.Notification;
import com.aresa.core.port.in.NotificationUseCase;
import com.aresa.exception.ForbiddenException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/notifications")
public class InternalNotificationController {
    private final NotificationUseCase service;
    private final byte[] token;

    public InternalNotificationController(NotificationUseCase service,
                                          @Value("${app.notification.event-token}") String token) {
        this.service = service;
        this.token = token.getBytes(StandardCharsets.UTF_8);
    }

    @PostMapping("/security-deliveries")
    public ApiResponse<Notification> security(@RequestHeader(value = "X-Service-Token", required = false) String credential,
                                               @Valid @RequestBody SecurityDelivery request) {
        authorize(credential);
        String channel = request.channel() == null ? "EMAIL" : request.channel();
        String title = request.title() == null ? "Cảnh báo bảo mật" : request.title();
        return ApiResponse.ok(service.ingest(request.eventId(), "AccountSecurityChanged", request.recipientId(),
                channel, "v1", "security", null, title));
    }

    @PostMapping("/ingest")
    public ApiResponse<Notification> ingest(@RequestHeader(value = "X-Service-Token", required = false) String credential,
                                             @Valid @RequestBody IngestEvent request) {
        authorize(credential);
        String channel = request.channel() == null ? "INAPP" : request.channel();
        return ApiResponse.ok(service.ingest(request.eventId(), request.eventType(), request.recipientId(),
                channel, "v1", request.eventType(), request.resourceId(), request.title(), request.reason()));
    }

    private void authorize(String credential) {
        if (token.length < 32 || credential == null
                || !MessageDigest.isEqual(token, credential.getBytes(StandardCharsets.UTF_8))) {
            throw new ForbiddenException("Yêu cầu phải đến từ dịch vụ được phép.");
        }
    }

    public record IngestEvent(@NotNull UUID eventId, @NotNull UUID recipientId,
                              @NotBlank @Size(max = 64) String eventType, UUID resourceId,
                              @Pattern(regexp = "INAPP|EMAIL") String channel,
                              @NotBlank @Size(max = 500) String title, @Size(max = 2000) String reason) {}

    public record SecurityDelivery(@NotNull UUID eventId, @NotNull UUID recipientId,
                                   @Pattern(regexp = "INAPP|EMAIL") String channel,
                                   @Size(max = 500) String title) {}
}
