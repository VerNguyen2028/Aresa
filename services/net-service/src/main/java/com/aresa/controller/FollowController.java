package com.aresa.controller;

import org.springframework.web.bind.annotation.*;

import com.aresa.common.ApiResponse;
import com.aresa.common.Idempotency;
import com.aresa.dto.FollowStateResponse;
import com.aresa.entity.TargetType;
import com.aresa.service.FollowService;
import com.aresa.service.IdempotencyService;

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

    private final IdempotencyService idempotencyService;

    /** Trạng thái đích: PUT lặp lại trả cùng kết quả, không toggle. */
    @PutMapping("/{type}/{targetId}")
    @Operation(summary = "Follow (following=true, kèm followerCount/version)")
    public ApiResponse<FollowStateResponse> follow(
            @RequestHeader("X-User-Id")
            String userId,

            @PathVariable
            TargetType type,

            @PathVariable
            String targetId,

            @RequestHeader(value = "Idempotency-Key", required = false)
            String idempotencyKey) {

        return ApiResponse.ok(idempotencyService.execute(
                userId, "follow.set", type + ":" + targetId, idempotencyKey,
                Idempotency.hash("follow", type, targetId), FollowStateResponse.class,
                () -> {
                    followService.follow(userId, type, targetId);
                    return followService.state(userId, type, targetId);
                }));
    }

    /** DELETE lặp lại vẫn thành công; trả following=false (UC-FE-14, UC-NET-09). */
    @DeleteMapping("/{type}/{targetId}")
    @Operation(summary = "Unfollow (following=false, kèm followerCount/version)")
    public ApiResponse<FollowStateResponse> unfollow(
            @RequestHeader("X-User-Id")
            String userId,

            @PathVariable
            TargetType type,

            @PathVariable
            String targetId,

            @RequestHeader(value = "Idempotency-Key", required = false)
            String idempotencyKey) {

        return ApiResponse.ok(idempotencyService.execute(
                userId, "follow.unset", type + ":" + targetId, idempotencyKey,
                Idempotency.hash("unfollow", type, targetId), FollowStateResponse.class,
                () -> {
                    followService.unfollow(userId, type, targetId);
                    return followService.state(userId, type, targetId);
                }));
    }
}
