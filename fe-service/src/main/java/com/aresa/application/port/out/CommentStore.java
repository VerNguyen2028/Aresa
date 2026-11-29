package com.aresa.application.port.out;

import com.aresa.domain.Comment;
import com.aresa.domain.CommentState;
import java.util.List;
import java.util.Optional;

public interface CommentStore {
    Optional<Comment> findById(String id);
    Optional<Comment> findByAuthorIdAndClientOperationId(String authorId, String operationId);
    List<Comment> findByPostIdAndStateOrderByCreatedAtAsc(String postId, CommentState state);
    Comment save(Comment comment);
}