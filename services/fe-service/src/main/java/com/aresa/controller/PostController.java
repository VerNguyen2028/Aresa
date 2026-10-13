package com.aresa.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.aresa.common.ApiResponse;
import com.aresa.dto.CreatePostRequest;
import com.aresa.dto.CreateRepostRequest;
import com.aresa.dto.PostResponse;
import com.aresa.dto.UpdatePostRequest;
import com.aresa.service.PostService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;

    @PostMapping
    public ResponseEntity<ApiResponse<PostResponse>>
    create(
            @RequestHeader("X-User-Id")
            String userId,

            @RequestHeader(value = "Idempotency-Key", required = false)
            String idempotencyKey,

            @Valid
            @RequestBody
            CreatePostRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        ApiResponse.created(
                                postService.create(
                                        userId,
                                        request,
                                        idempotencyKey
                                )
                        )
                );
    }

    @PostMapping("/{id}/reposts")
    public ResponseEntity<ApiResponse<PostResponse>> repost(
            @RequestHeader("X-User-Id") String userId,
            @PathVariable String id,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody CreateRepostRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(postService.repost(userId, id, request, idempotencyKey)));
    }

    @GetMapping("/{id}")
    public ApiResponse<PostResponse> get(
            @RequestHeader("X-User-Id")
            String userId,

            @PathVariable
            String id) {

        return ApiResponse.ok(
                postService.get(userId, id)
        );
    }

    @PatchMapping("/{id}")
    public ApiResponse<PostResponse> update(
            @RequestHeader("X-User-Id")
            String userId,

            @PathVariable
            String id,

            @Valid
            @RequestBody
            UpdatePostRequest request) {

        return ApiResponse.ok(
                postService.update(
                        userId,
                        id,
                        request
                )
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @RequestHeader("X-User-Id")
            String userId,

            @PathVariable
            String id,

            @RequestParam(required = false)
            Long expectedVersion) {

        postService.delete(
                userId,
                id,
                expectedVersion
        );

        return ResponseEntity
                .noContent()
                .build();
    }
}