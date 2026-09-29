package com.aresa.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.aresa.common.ApiResponse;
import com.aresa.dto.PostResponse;
import com.aresa.dto.FeedPageResponse;
import com.aresa.service.FeedService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(
        name = "Feed",
        description = "Bảng tin Aresa"
)
public class FeedController {

    private final FeedService feedService;

    @GetMapping("/feed/scroll")
    @Operation(summary = "Bảng tin có cursor, size tối đa 50")
    public ApiResponse<FeedPageResponse> scroll(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(feedService.getFeedPage(userId, cursor, size));
    }

    @GetMapping("/feed")
    @Operation(
            summary = "Lấy bảng tin người dùng"
    )
    public ResponseEntity<
            ApiResponse<List<PostResponse>>
            > feed(

            @RequestHeader("X-User-Id")
            String userId) {

        return ResponseEntity.ok(
                ApiResponse.ok(
                        feedService.getFeed(userId)
                )
        );
    }
}