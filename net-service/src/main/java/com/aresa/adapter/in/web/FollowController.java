package com.aresa.adapter.in.web;

import org.springframework.web.bind.annotation.*;

import com.aresa.domain.Idempotency;
import com.aresa.adapter.in.web.dto.FollowStateResponse;
import com.aresa.application.model.FollowState;
import com.aresa.domain.TargetType;
import com.aresa.application.port.in.FollowUseCase;
import com.aresa.application.port.in.IdempotencyUseCase;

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

    private final FollowUseCase followService;

    private final IdempotencyUseCase idempotencyService;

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

        FollowState state = idempotencyService.execute(
                userId, "follow.set", type + ":" + targetId, idempotencyKey,
                Idempotency.hash("follow", type, targetId), FollowState.class,
                () -> {
                    followService.follow(userId, type, targetId);
                    return followService.state(userId, type, targetId);
                });
        return ApiResponse.ok(followStateResponse(state));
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

        FollowState state = idempotencyService.execute(
                userId, "follow.unset", type + ":" + targetId, idempotencyKey,
                Idempotency.hash("unfollow", type, targetId), FollowState.class,
                () -> {
                    followService.unfollow(userId, type, targetId);
                    return followService.state(userId, type, targetId);
                });
        return ApiResponse.ok(followStateResponse(state));
    }

    private static FollowStateResponse followStateResponse(FollowState state) {
        return new FollowStateResponse(state.targetType(), state.targetId(), state.following(),
                state.followerCount(), state.version());
    }
}
