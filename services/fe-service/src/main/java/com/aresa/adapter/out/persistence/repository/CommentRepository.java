package com.aresa.adapter.out.persistence.repository;

import com.aresa.application.port.out.CommentStore;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.domain.Comment;
import com.aresa.domain.CommentState;

public interface CommentRepository
        extends JpaRepository<Comment, String>, CommentStore {

    java.util.Optional<Comment> findByAuthorIdAndClientOperationId(
            String authorId, String clientOperationId);

    List<Comment>
    findByPostIdAndStateOrderByCreatedAtAsc(
            String postId,
            CommentState state
    );
}