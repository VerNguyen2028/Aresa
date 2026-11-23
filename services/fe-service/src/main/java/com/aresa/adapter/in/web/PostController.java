package com.aresa.adapter.in.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.aresa.common.ApiResponse;
import com.aresa.dto.CreatePostRequest;
import com.aresa.dto.CreateRepostRequest;
import com.aresa.dto.PostResponse;
import com.aresa.dto.UpdatePostRequest;
import com.aresa.application.port.in.PostUseCase;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RestController
@RequestMapping("/api/v1/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostUseCase postService;

    @Transactional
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

    @Transactional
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

    @Transactional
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

    @Transactional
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
