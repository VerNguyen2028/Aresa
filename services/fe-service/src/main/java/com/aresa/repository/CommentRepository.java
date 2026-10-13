package com.aresa.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.Comment;
import com.aresa.entity.CommentState;

public interface CommentRepository
        extends JpaRepository<Comment, String> {

    java.util.Optional<Comment> findByAuthorIdAndClientOperationId(
            String authorId, String clientOperationId);

    List<Comment>
    findByPostIdAndStateOrderByCreatedAtAsc(
            String postId,
            CommentState state
    );
}