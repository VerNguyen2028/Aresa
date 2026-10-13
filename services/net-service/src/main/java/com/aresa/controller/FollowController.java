package com.aresa.controller;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.aresa.common.ApiResponse;
import com.aresa.dto.FollowResponse;
import com.aresa.entity.TargetType;
import com.aresa.service.FollowService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/follows")
@RequiredArgsConstructor
@Tag(
        name = "Follow",
        description = "Theo dõi thành viên hoặc doanh nghiệp (type = member | company)"
)
public class FollowController {

    private final FollowService followService;

    @PutMapping("/{type}/{targetId}")
    @Operation(summary = "Follow (trạng thái đích, idempotent)")
    public ApiResponse<FollowResponse> follow(
            @RequestHeader("X-User-Id") String userId,
            @PathVariable String type,
            @PathVariable String targetId) {
        TargetType targetType = TargetType.parse(type);
        followService.follow(userId, targetType, targetId);
        return ApiResponse.ok(state(targetType, targetId, true));
    }

    @DeleteMapping("/{type}/{targetId}")
    @Operation(summary = "Unfollow (trạng thái đích, idempotent); trả following=false và counter")
    public ApiResponse<FollowResponse> unfollow(
            @RequestHeader("X-User-Id") String userId,
            @PathVariable String type,
            @PathVariable String targetId) {
        TargetType targetType = TargetType.parse(type);
        followService.unfollow(userId, targetType, targetId);
        return ApiResponse.ok(state(targetType, targetId, false));
    }

    private FollowResponse state(TargetType type, String targetId, boolean following) {
        return new FollowResponse(type == TargetType.COMPANY ? "COMPANY" : "MEMBER",
                targetId, following, followService.followerCount(type, targetId));
    }
}
