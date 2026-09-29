package com.aresa.controller;

import java.util.Map;
import java.util.List;

import org.springframework.web.bind.annotation.*;

import com.aresa.common.ApiResponse;
import com.aresa.service.NetworkQueryService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/network")
@RequiredArgsConstructor
@Tag(
        name = "Network Query",
        description = "Truy vấn quan hệ mạng lưới"
)
public class NetworkQueryController {

    private final NetworkQueryService networkQueryService;

    @GetMapping("/{userId}/mutual")
    public ApiResponse<List<String>> mutual(
            @RequestHeader("X-User-Id") String currentUserId,
            @PathVariable String userId) {
        return ApiResponse.ok(networkQueryService.mutualConnections(currentUserId, userId));
    }

    @GetMapping("/{userId}/stats")
    public ApiResponse<Map<String, Long>> stats(
            @RequestHeader("X-User-Id") String currentUserId,
            @PathVariable String userId) {
        return ApiResponse.ok(Map.of("connectionCount",
                networkQueryService.connectionCount(currentUserId, userId)));
    }

    @GetMapping("/{userId}/relationship")
    @Operation(
            summary = "Kiểm tra quan hệ giữa hai người dùng"
    )
    public ApiResponse<Map<String, Object>>
    relationship(
            @RequestHeader("X-User-Id")
            String currentUserId,

            @PathVariable
            String userId) {

        return ApiResponse.ok(
                networkQueryService.relationship(
                        currentUserId,
                        userId
                )
        );
    }
}