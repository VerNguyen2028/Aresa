package com.aresa.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.aresa.common.ApiResponse;
import com.aresa.service.FeedService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Feed", description = "Bảng tin và feed cho FE")
public class FeedController {

    private final FeedService feedService;

    @GetMapping("/feed")
    @Operation(summary = "Lấy feed mẫu", description = "Trả về danh sách post mẫu khi service backend chưa hoàn tất")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> feed(
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return ResponseEntity.ok(ApiResponse.ok(feedService.getFeed(userId)));
    }
}
