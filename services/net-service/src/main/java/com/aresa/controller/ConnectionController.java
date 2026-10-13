package com.aresa.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.aresa.common.ApiResponse;
import com.aresa.dto.CreateInvitationRequest;
import com.aresa.dto.InvitationResponse;
import com.aresa.dto.ConnectionResponse;
import com.aresa.dto.PageResponse;
import com.aresa.service.ConnectionService;
import com.aresa.service.InvitationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/connections")
@RequiredArgsConstructor
@Tag(
        name = "Connections",
        description = "Quản lý kết nối nghề nghiệp"
)
public class ConnectionController {

    private final InvitationService invitationService;

    private final ConnectionService connectionService;

    @PostMapping("/invitations")
    @Operation(
            summary = "Gửi lời mời kết nối"
    )
    public ResponseEntity<ApiResponse<InvitationResponse>>
    createInvitation(
            @RequestHeader("X-User-Id")
            String userId,

            @Valid
            @RequestBody
            CreateInvitationRequest request) {

        InvitationResponse response =
                invitationService.create(
                        userId,
                        request
                );

        if (response.senderId().equals(request.targetId())) {
            return ResponseEntity.ok(ApiResponse.ok(response));
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(response));
    }

    @PostMapping(
            "/invitations/{id}/accept"
    )
    @Operation(
            summary = "Chấp nhận lời mời kết nối"
    )
    public ApiResponse<InvitationResponse> accept(
            @RequestHeader("X-User-Id")
            String userId,

            @PathVariable
            String id, @RequestParam long expectedVersion) {

        return ApiResponse.ok(
                invitationService.accept(userId, id, expectedVersion)
        );
    }

    @PostMapping(
            "/invitations/{id}/reject"
    )
    @Operation(
            summary = "Từ chối lời mời kết nối"
    )
    public ApiResponse<InvitationResponse> reject(
            @RequestHeader("X-User-Id")
            String userId,

            @PathVariable
            String id, @RequestParam long expectedVersion) {

        return ApiResponse.ok(
                invitationService.reject(userId, id, expectedVersion)
        );
    }

    @PostMapping(
            "/invitations/{id}/withdraw"
    )
    @Operation(
            summary = "Thu hồi lời mời kết nối"
    )
    public ApiResponse<InvitationResponse> withdraw(
            @RequestHeader("X-User-Id")
            String userId,

            @PathVariable
            String id, @RequestParam long expectedVersion) {

        return ApiResponse.ok(
                invitationService.withdraw(userId, id, expectedVersion)
        );
    }

    @GetMapping("/invitations/received")
    public ApiResponse<List<InvitationResponse>>
    received(
            @RequestHeader("X-User-Id")
            String userId) {

        return ApiResponse.ok(
                invitationService.received(userId)
        );
    }

    @GetMapping("/invitations/sent")
    public ApiResponse<List<InvitationResponse>>
    sent(
            @RequestHeader("X-User-Id")
            String userId) {

        return ApiResponse.ok(
                invitationService.sent(userId)
        );
    }

    @GetMapping("/page")
    public ApiResponse<PageResponse<ConnectionResponse>> page(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="20") int size) {
        return ApiResponse.ok(PageResponse.of(
                connectionService.getConnectionsPage(userId, page, size),
                c -> ConnectionResponse.from(c, userId)));
    }

    @GetMapping
    public ApiResponse<List<ConnectionResponse>> getConnections(
            @RequestHeader("X-User-Id") String userId) {
        return ApiResponse.ok(connectionService.getConnections(userId).stream()
                .map(c -> ConnectionResponse.from(c, userId))
                .toList());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void>
    removeConnection(
            @RequestHeader("X-User-Id")
            String userId,

            @PathVariable
            String id) {

        connectionService.removeConnection(
                userId,
                id
        );

        return ResponseEntity.noContent().build();
    }
}