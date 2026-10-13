package com.aresa.dto;

import java.time.LocalDateTime;

import com.aresa.entity.Comment;
import com.aresa.entity.CommentState;

public record CommentResponse(
        String id,
        String postId,
        String parentId,
        String authorId,
        String body,
        CommentState state,
        Long version,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static CommentResponse from(Comment c) {
        return new CommentResponse(c.getId(), c.getPostId(), c.getParentId(), c.getAuthorId(),
                c.getBody(), c.getState(), c.getVersion(), c.getCreatedAt(), c.getUpdatedAt());
    }
}
