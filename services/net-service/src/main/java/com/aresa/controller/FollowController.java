package com.aresa.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.aresa.common.ApiResponse;
import com.aresa.entity.FollowEdge;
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
        description = "Theo dõi người dùng hoặc doanh nghiệp"
)
public class FollowController {

    private final FollowService followService;

    @PutMapping("/{type}/{targetId}")
    @Operation(summary = "Follow")
    public ApiResponse<FollowEdge> follow(
            @RequestHeader("X-User-Id")
            String userId,

            @PathVariable
            TargetType type,

            @PathVariable
            String targetId) {

        return ApiResponse.ok(
                followService.follow(
                        userId,
                        type,
                        targetId
                )
        );
    }

    @DeleteMapping("/{type}/{targetId}")
    @Operation(summary = "Unfollow")
    public ResponseEntity<Void> unfollow(
            @RequestHeader("X-User-Id")
            String userId,

            @PathVariable
            TargetType type,

            @PathVariable
            String targetId) {

        followService.unfollow(
                userId,
                type,
                targetId
        );

        return ResponseEntity
                .noContent()
                .build();
    }
}