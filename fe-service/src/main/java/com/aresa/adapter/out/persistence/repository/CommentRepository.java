package com.aresa.adapter.out.persistence.repository;

import com.aresa.adapter.out.persistence.entity.CommentEntity;
import com.aresa.domain.CommentState;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentRepository extends JpaRepository<CommentEntity, String> {
    Optional<CommentEntity> findByAuthorIdAndClientOperationId(String authorId, String clientOperationId);
    List<CommentEntity> findByPostIdAndStateOrderByCreatedAtAsc(String postId, CommentState state);
}
