package com.aresa.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.aresa.common.ApiResponse;
import com.aresa.dto.ModerationQueueItemResponse;
import com.aresa.service.ModerationQueueService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@Tag(name = "ModerationQueue", description = "CT-GOV.ListModerationQueue")
public class ModerationQueueController {

    private final ModerationQueueService moderationQueueService;

    @GetMapping("/api/v1/gov/moderation-queue")
    @Operation(summary = "Danh sách case đang mở", description = "source: ALL | USER_REPORT | AI_FLAG")
    public ResponseEntity<ApiResponse<List<ModerationQueueItemResponse>>> list(
            @RequestParam(required = false, defaultValue = "ALL") String source) {
        return ResponseEntity.ok(ApiResponse.ok(moderationQueueService.list(source)));
    }
}
