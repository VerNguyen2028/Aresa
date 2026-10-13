package com.aresa.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.aresa.common.ApiResponse;
import com.aresa.dto.ConnectionResponse;
import com.aresa.dto.InvitationResponse;
import com.aresa.dto.PageResponse;
import com.aresa.service.ConnectionService;
import com.aresa.service.InvitationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

/** Route theo SFS: GET /me/connection-invitations (UC-NET-05) và GET /me/connections (UC-NET-11). */
@RestController
@RequestMapping("/api/v1/me")
@RequiredArgsConstructor
@Tag(name = "Me", description = "Dữ liệu mạng lưới của chính thành viên")
public class MeController {

    private final InvitationService invitationService;
    private final ConnectionService connectionService;

    @GetMapping("/connection-invitations")
    @Operation(summary = "Lời mời đã gửi/đã nhận; direction=received|sent|all, status mặc định PENDING")
    public ApiResponse<List<InvitationResponse>> invitations(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam(required = false) String direction,
            @RequestParam(required = false) String status) {
        return ApiResponse.ok(invitationService.list(userId, direction, status));
    }

    @GetMapping("/connections")
    @Operation(summary = "Kết nối của tôi (phân trang, sắp xếp ổn định theo thời điểm kết nối)")
    public ApiResponse<PageResponse<ConnectionResponse>> connections(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(PageResponse.of(
                connectionService.getConnectionsPage(userId, page, size),
                c -> ConnectionResponse.from(c, userId)));
    }
}
