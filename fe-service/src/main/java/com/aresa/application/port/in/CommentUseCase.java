package com.aresa.application.port.in;

import com.aresa.domain.Comment;
import com.aresa.dto.CreateCommentRequest;
import com.aresa.dto.UpdateCommentRequest;
import java.util.List;

public interface CommentUseCase {
    Comment create(String userId, String postId, CreateCommentRequest request, String idempotencyHeader);
    List<Comment> getComments(String userId, String postId);
    Comment update(String userId, String commentId, UpdateCommentRequest request);
    void delete(String userId, String commentId);
}