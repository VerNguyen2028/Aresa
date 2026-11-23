package com.aresa.adapter.in.web;

import java.util.List;
import org.springframework.data.domain.Page;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.aresa.domain.Idempotency;
import com.aresa.adapter.in.web.dto.CreateInvitationRequest;
import com.aresa.adapter.in.web.dto.InvitationResponse;
import com.aresa.application.model.CreateInvitationCommand;
import com.aresa.application.model.InvitationView;
import com.aresa.domain.Connection;
import com.aresa.application.port.in.ConnectionUseCase;
import com.aresa.application.port.in.IdempotencyUseCase;
import com.aresa.application.port.in.InvitationUseCase;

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

    private final InvitationUseCase invitationService;

    private final ConnectionUseCase connectionService;

    private final IdempotencyUseCase idempotencyService;

    @PostMapping("/invitations")
    @Operation(
            summary = "Gửi lời mời kết nối"
    )
    public ResponseEntity<ApiResponse<InvitationResponse>>
    createInvitation(
            @RequestHeader("X-User-Id")
            String userId,

            @RequestHeader(value = "Idempotency-Key", required = false)
            String idempotencyKey,

            @Valid
            @RequestBody
            CreateInvitationRequest request) {

        // Retry cùng key + cùng payload trả lại lời mời cũ; khác payload → 409 IDEMPOTENCY_CONFLICT.
        InvitationView result =
                idempotencyService.execute(
                        userId, "invitation.create", request.targetId(), idempotencyKey,
                        Idempotency.hash(request.targetId(), request.message()),
                        InvitationView.class,
                        () -> invitationService.create(userId,
                                new CreateInvitationCommand(request.targetId(), request.message()))
                );
        InvitationResponse response = invitationResponse(result);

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
                invitationResponse(invitationService.accept(userId, id, expectedVersion))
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
                invitationResponse(invitationService.reject(userId, id, expectedVersion))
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
                invitationResponse(invitationService.withdraw(userId, id, expectedVersion))
        );
    }

    @GetMapping("/invitations/received")
    public ApiResponse<List<InvitationResponse>>
    received(
            @RequestHeader("X-User-Id")
            String userId) {

        return ApiResponse.ok(
                invitationService.received(userId).stream().map(ConnectionController::invitationResponse).toList()
        );
    }

    @GetMapping("/invitations/sent")
    public ApiResponse<List<InvitationResponse>>
    sent(
            @RequestHeader("X-User-Id")
            String userId) {

        return ApiResponse.ok(
                invitationService.sent(userId).stream().map(ConnectionController::invitationResponse).toList()
        );
    }

    @GetMapping("/page")
    public ApiResponse<Page<Connection>> page(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="20") int size) {
        return ApiResponse.ok(connectionService.getConnectionsPage(userId, page, size));
    }

    @GetMapping
    public ApiResponse<List<Connection>>
    getConnections(
            @RequestHeader("X-User-Id")
            String userId) {

        return ApiResponse.ok(
                connectionService
                        .getConnections(userId)
        );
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

    private static InvitationResponse invitationResponse(InvitationView invitation) {
        return new InvitationResponse(invitation.id(), invitation.senderId(), invitation.receiverId(),
                invitation.message(), invitation.status(), invitation.version(), invitation.createdAt());
    }
}