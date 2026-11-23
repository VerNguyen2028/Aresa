package com.aresa.adapter.in.web;

import java.util.Map;
import java.util.List;

import org.springframework.web.bind.annotation.*;

import com.aresa.adapter.in.web.ApiResponse;
import com.aresa.application.port.in.NetworkQueryUseCase;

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

    private final NetworkQueryUseCase networkQueryService;
    private final com.aresa.application.port.in.SuggestionUseCase suggestionService;

    @GetMapping("/suggestions")
    @Operation(summary = "UC-NET-12: gợi ý người có thể biết (đã lọc kết nối/chặn/ẩn/đang mời)")
    public ApiResponse<List<com.aresa.adapter.in.web.dto.SuggestionResponse>> suggestions(
            @RequestHeader("X-User-Id") String currentUserId,
            @RequestParam(defaultValue = "20") int limit) {
        return ApiResponse.ok(suggestionService.suggestions(currentUserId, limit));
    }

    @PostMapping("/relationships/batch")
    @Operation(summary = "CT-NET: truy vấn tối đa 100 quan hệ theo lô")
    public ApiResponse<com.aresa.adapter.in.web.dto.BatchRelationshipResponse> relationships(
            @RequestHeader("X-User-Id") String currentUserId,
            @jakarta.validation.Valid @RequestBody com.aresa.adapter.in.web.dto.BatchRelationshipRequest request) {
        return ApiResponse.ok(new com.aresa.adapter.in.web.dto.BatchRelationshipResponse(
                networkQueryService.relationships(currentUserId, request.targetIds())));
    }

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