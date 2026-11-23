package com.aresa.adapter.in.web;

import org.springframework.web.bind.annotation.*;

import com.aresa.common.ApiResponse;
import com.aresa.dto.FeedPageResponse;
import com.aresa.application.port.in.FeedUseCase;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(
        name = "Feed",
        description = "Bảng tin Aresa"
)
public class FeedController {

    private final FeedUseCase feedService;

    @GetMapping("/feed/scroll")
    @Operation(summary = "Bảng tin có cursor, size tối đa 50")
    public ApiResponse<FeedPageResponse> scroll(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(feedService.getFeedPage(userId, cursor, size));
    }

    /** UC-FE-06/08: bảng tin có cursor; không truyền cursor = trang đầu. Kết quả đã lọc quyền tại FE. */
    @GetMapping("/feed")
    @Operation(
            summary = "Lấy bảng tin người dùng (cursor, size tối đa 50)"
    )
    public ApiResponse<FeedPageResponse> feed(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(feedService.getFeedPage(userId, cursor, size));
    }
}
