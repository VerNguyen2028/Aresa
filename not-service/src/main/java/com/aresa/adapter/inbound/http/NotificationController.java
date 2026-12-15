package com.aresa.adapter.inbound.http;

import com.aresa.common.ApiResponse;
import com.aresa.core.model.ChannelPreference;
import com.aresa.core.model.DeliveryAttempt;
import com.aresa.core.model.Notification;
import com.aresa.core.port.in.NotificationUseCase;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationUseCase service;
    private final JdbcTemplate jdbc;

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }

    @GetMapping("/health/ready")
    public Map<String, String> ready() {
        jdbc.queryForObject("SELECT count(*) FROM (SELECT 1 FROM notifications LIMIT 1) probe", Integer.class);
        return Map.of("status", "UP");
    }

    @GetMapping("/me/notifications")
    public ApiResponse<List<Notification>> inbox(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(service.inbox(owner(jwt)));
    }

    @GetMapping("/me/notifications/unread")
    public ApiResponse<Map<String, Boolean>> unread(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(Map.of("hasUnread", service.hasUnread(owner(jwt))));
    }

    @PatchMapping("/me/notifications/{id}/read")
    public ApiResponse<Notification> read(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return ApiResponse.ok(service.markRead(owner(jwt), id));
    }

    @PatchMapping("/me/notifications/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void readAll(@AuthenticationPrincipal Jwt jwt) {
        service.readAll(owner(jwt));
    }

    @DeleteMapping("/me/notifications/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void dismiss(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        service.dismiss(owner(jwt), id);
    }

    @PutMapping("/me/notification-preferences")
    public ApiResponse<ChannelPreference> preference(@AuthenticationPrincipal Jwt jwt,
                                                      @RequestBody Map<String, Object> body) {
        String group = String.valueOf(body.getOrDefault("group", ""));
        boolean enabled = Boolean.parseBoolean(String.valueOf(body.getOrDefault("enabled", "true")));
        return ApiResponse.ok(service.updatePreference(owner(jwt), group, enabled));
    }

    @GetMapping("/me/notification-preferences")
    public ApiResponse<List<ChannelPreference>> preferences(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(service.listPreferences(owner(jwt)));
    }

    @PostMapping("/notifications/{id}/retry")
    public ApiResponse<DeliveryAttempt> retry(@PathVariable UUID id) {
        return ApiResponse.ok(service.retry(id));
    }

    private static UUID owner(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
