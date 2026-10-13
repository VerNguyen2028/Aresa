package com.aresa.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.aresa.common.ApiResponse;
import com.aresa.dto.CommentResponse;
import com.aresa.dto.CreateCommentRequest;
import com.aresa.dto.HiddenPostResponse;
import com.aresa.dto.ReactionRequest;
import com.aresa.dto.ReactionResponse;
import com.aresa.dto.SaveStateResponse;
import com.aresa.dto.SavedPostResponse;
import com.aresa.dto.UpdateCommentRequest;
import com.aresa.service.CommentService;
import com.aresa.service.EngagementService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class EngagementController {

    private final EngagementService engagementService;

    private final CommentService commentService;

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
                ReactionResponse.from(
                        engagementService.react(
                                userId,
                                postId,
                                request.reactionType()
                        )
                )
        );
    }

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

    @PutMapping("/me/saved-posts/{postId}")
    public ApiResponse<SaveStateResponse> save(
            @RequestHeader("X-User-Id")
            String userId,

            @PathVariable
            String postId) {

        engagementService.savePost(userId, postId);
        return ApiResponse.ok(new SaveStateResponse(postId, true));
    }

    @GetMapping("/me/saved-posts")
    public ApiResponse<List<SavedPostResponse>> savedPosts(
            @RequestHeader("X-User-Id") String userId) {
        return ApiResponse.ok(engagementService.getSavedPosts(userId));
    }

    @DeleteMapping("/me/saved-posts/{postId}")
    public ApiResponse<SaveStateResponse> unsave(
            @RequestHeader("X-User-Id")
            String userId,

            @PathVariable
            String postId) {

        engagementService.unsavePost(userId, postId);
        return ApiResponse.ok(new SaveStateResponse(postId, false));
    }

    @PutMapping("/me/hidden-posts/{postId}")
    public ApiResponse<HiddenPostResponse> hide(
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
                HiddenPostResponse.from(
                        engagementService.hidePost(userId, postId, reason)
                )
        );
    }

    @PostMapping("/posts/{postId}/comments")
    public ApiResponse<CommentResponse> comment(
            @RequestHeader("X-User-Id")
            String userId,

            @PathVariable
            String postId,

            @Valid
            @RequestBody
            CreateCommentRequest request) {

        return ApiResponse.created(
                CommentResponse.from(
                        commentService.create(userId, postId, request)
                )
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

    @PatchMapping("/comments/{commentId}")
    public ApiResponse<CommentResponse> updateComment(
            @RequestHeader("X-User-Id") String userId,
            @PathVariable String commentId,
            @Valid @RequestBody UpdateCommentRequest request) {
        return ApiResponse.ok(CommentResponse.from(commentService.update(userId, commentId, request)));
    }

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