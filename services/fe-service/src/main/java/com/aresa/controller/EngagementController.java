package com.aresa.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.aresa.common.ApiResponse;
import com.aresa.dto.CreateCommentRequest;
import com.aresa.dto.PostResponse;
import com.aresa.dto.UpdateCommentRequest;
import com.aresa.dto.ReactionRequest;
import com.aresa.entity.Comment;
import com.aresa.entity.HiddenPost;
import com.aresa.entity.Reaction;
import com.aresa.entity.SavedPost;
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
    public ApiResponse<Reaction> reaction(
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
    public ApiResponse<SavedPost> save(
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
    public ApiResponse<List<PostResponse>> savedPosts(
            @RequestHeader("X-User-Id") String userId) {
        return ApiResponse.ok(engagementService.getSavedPosts(userId));
    }

    @DeleteMapping("/me/saved-posts/{postId}")
    public ResponseEntity<Void> unsave(
            @RequestHeader("X-User-Id")
            String userId,

            @PathVariable
            String postId) {

        engagementService.unsavePost(
                userId,
                postId
        );

        return ResponseEntity.noContent().build();
    }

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

    @PostMapping("/posts/{postId}/comments")
    public ApiResponse<Comment> comment(
            @RequestHeader("X-User-Id")
            String userId,

            @PathVariable
            String postId,

            @Valid
            @RequestBody
            CreateCommentRequest request) {

        return ApiResponse.created(
                commentService.create(
                        userId,
                        postId,
                        request
                )
        );
    }

    @GetMapping("/posts/{postId}/comments")
    public ApiResponse<List<Comment>> comments(
            @RequestHeader("X-User-Id") String userId,
            @PathVariable String postId) {

        return ApiResponse.ok(
                commentService.getComments(
                        userId, postId
                )
        );
    }

    @PatchMapping("/comments/{commentId}")
    public ApiResponse<Comment> updateComment(
            @RequestHeader("X-User-Id") String userId,
            @PathVariable String commentId,
            @Valid @RequestBody UpdateCommentRequest request) {
        return ApiResponse.ok(commentService.update(userId, commentId, request));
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