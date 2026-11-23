package com.aresa.adapter.in.web;

import java.time.LocalDateTime;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import com.aresa.adapter.in.web.ApiResponse;
import com.aresa.adapter.in.web.dto.ConnectionPageResponse;
import com.aresa.adapter.in.web.dto.HiddenSuggestionRequest;
import com.aresa.adapter.in.web.dto.InvitationPageResponse;
import com.aresa.domain.InvitationDirection;
import com.aresa.domain.InvitationStatus;
import com.aresa.application.port.in.ConnectionUseCase;
import com.aresa.application.port.in.InvitationUseCase;
import com.aresa.application.port.in.SuggestionUseCase;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Các API "của tôi" theo SFS: UC-NET-05, UC-NET-11, UC-NET-13. */
@RestController
@RequestMapping("/api/v1/me")
@RequiredArgsConstructor
@Tag(name = "Me", description = "Lời mời, kết nối và gợi ý của người dùng hiện tại")
public class MeController {

    private final InvitationUseCase invitationService;
    private final ConnectionUseCase connectionService;
    private final SuggestionUseCase suggestionService;

    @GetMapping("/connection-invitations")
    @Operation(summary = "UC-NET-05: xem/lọc lời mời theo hướng, trạng thái, thời gian, cursor")
    public ApiResponse<InvitationPageResponse> invitations(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam(required = false) InvitationDirection direction,
            @RequestParam(required = false) InvitationStatus status,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(invitationService.list(userId, direction, status, from, to, cursor, size));
    }

    @GetMapping("/connections")
    @Operation(summary = "UC-NET-11: kết nối của tôi, phân trang cursor")
    public ApiResponse<ConnectionPageResponse> connections(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(connectionService.getConnectionsByCursor(userId, cursor, size));
    }

    @PutMapping("/hidden-suggestions/{userId}")
    @Operation(summary = "UC-NET-13: ẩn gợi ý (idempotent, không chặn người đó)")
    public ApiResponse<java.util.Map<String, Object>> hideSuggestion(
            @RequestHeader("X-User-Id") String currentUserId,
            @PathVariable("userId") String targetUserId,
            @Valid @RequestBody(required = false) HiddenSuggestionRequest request) {
        suggestionService.hide(currentUserId, targetUserId,
                request == null ? null : request.feedback());
        return ApiResponse.ok(java.util.Map.of("targetUserId", targetUserId, "hidden", true));
    }
}
