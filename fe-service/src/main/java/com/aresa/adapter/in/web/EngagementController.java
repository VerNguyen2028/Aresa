package com.aresa.adapter.in.web;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.aresa.common.ApiResponse;
import com.aresa.dto.CreateCommentRequest;
import com.aresa.dto.CommentResponse;
import com.aresa.dto.ReactionResponse;
import com.aresa.dto.SavedPostPageResponse;
import com.aresa.dto.SavedStateResponse;
import com.aresa.dto.UpdateCommentRequest;
import com.aresa.dto.ReactionRequest;
import com.aresa.domain.HiddenPost;
import com.aresa.application.port.in.CommentUseCase;
import com.aresa.application.port.in.EngagementUseCase;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class EngagementController {

    private final EngagementUseCase engagementService;

    private final CommentUseCase commentService;

    @Transactional
    @PutMapping("/posts/{postId}/reaction")
    public ApiResponse<ReactionResponse> reaction(
            @RequestHeader("X-User-Id")
            String userId,

            @PathVariable
            String postId,

            @Valid
            @RequestBody
            ReactionRequest request) {

        return ApiResponse.ok(
                engagementService.react(
                        userId,
                        postId,
                        request.reactionType()
                )
        );
    }

    @Transactional
    @DeleteMapping("/posts/{postId}/reaction")
    public ResponseEntity<Void> removeReaction(
            @RequestHeader("X-User-Id")
            String userId,

            @PathVariable
            String postId) {

        engagementService.removeReaction(
                userId,
                postId
        );

        return ResponseEntity.noContent().build();
    }

    @Transactional
    @PutMapping("/me/saved-posts/{postId}")
    public ApiResponse<SavedStateResponse> save(
            @RequestHeader("X-User-Id")
            String userId,

            @PathVariable
            String postId) {

        return ApiResponse.ok(
                engagementService.savePost(
                        userId,
                        postId
                )
        );
    }

    @GetMapping("/me/saved-posts")
    public ApiResponse<SavedPostPageResponse> savedPosts(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(engagementService.getSavedPosts(userId, cursor, size));
    }

    @Transactional
    @DeleteMapping("/me/saved-posts/{postId}")
    public ApiResponse<SavedStateResponse> unsave(
            @RequestHeader("X-User-Id")
            String userId,

            @PathVariable
            String postId) {

        return ApiResponse.ok(
                engagementService.unsavePost(
                        userId,
                        postId
                )
        );
    }

    @Transactional
    @PutMapping("/me/hidden-posts/{postId}")
    public ApiResponse<HiddenPost> hide(
            @RequestHeader("X-User-Id")
            String userId,

            @PathVariable
            String postId,

            @RequestParam(
                    required = false,
                    defaultValue = ""
            )
            String reason) {

        return ApiResponse.ok(
                engagementService.hidePost(
                        userId,
                        postId,
                        reason
                )
        );
    }

    @Transactional
    @PostMapping("/posts/{postId}/comments")
    public ApiResponse<CommentResponse> comment(
            @RequestHeader("X-User-Id")
            String userId,

            @PathVariable
            String postId,

            @RequestHeader(value = "Idempotency-Key", required = false)
            String idempotencyKey,

            @Valid
            @RequestBody
            CreateCommentRequest request) {

        return ApiResponse.created(
                CommentResponse.from(commentService.create(
                        userId,
                        postId,
                        request,
                        idempotencyKey
                ))
        );
    }

    @GetMapping("/posts/{postId}/comments")
    public ApiResponse<List<CommentResponse>> comments(
            @RequestHeader("X-User-Id") String userId,
            @PathVariable String postId) {

        return ApiResponse.ok(
                commentService.getComments(userId, postId).stream()
                        .map(CommentResponse::from)
                        .toList()
        );
    }

    @Transactional
    @PatchMapping("/comments/{commentId}")
    public ApiResponse<CommentResponse> updateComment(
            @RequestHeader("X-User-Id") String userId,
            @PathVariable String commentId,
            @Valid @RequestBody UpdateCommentRequest request) {
        return ApiResponse.ok(CommentResponse.from(commentService.update(userId, commentId, request)));
    }

    @Transactional
    @DeleteMapping("/comments/{commentId}")
    public ResponseEntity<Void> deleteComment(
            @RequestHeader("X-User-Id")
            String userId,

            @PathVariable
            String commentId) {

        commentService.delete(
                userId,
                commentId
        );

        return ResponseEntity.noContent().build();
    }
}
