package com.aresa.dto;

import com.aresa.domain.Comment;
import com.aresa.domain.CommentState;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;

public record CommentResponse(
        String id,
        String postId,
        String parentId,
        String authorId,
        String body,
        CommentState state,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Long version,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static CommentResponse from(Comment comment) {
        return new CommentResponse(comment.getId(), comment.getPostId(), comment.getParentId(),
                comment.getAuthorId(), comment.getBody(), comment.getState(), comment.getVersion(),
                comment.getCreatedAt(), comment.getUpdatedAt());
    }
}
