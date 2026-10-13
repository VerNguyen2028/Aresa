package com.aresa.repository;

import java.util.List;
import java.time.LocalDateTime;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.Post;
import com.aresa.entity.PostState;

public interface PostRepository
        extends JpaRepository<Post, String> {

    @Query("""
           SELECT p FROM Post p WHERE p.state = :state AND
             (:cursorAt IS NULL OR p.createdAt < :cursorAt OR
                (p.createdAt = :cursorAt AND p.id < :cursorId))
           ORDER BY p.createdAt DESC, p.id DESC
           """)
    List<Post> findFeedBatch(@Param("state") PostState state,
            @Param("cursorAt") LocalDateTime cursorAt,
            @Param("cursorId") String cursorId, Pageable pageable);

    java.util.Optional<Post> findByAuthorIdAndClientOperationId(
            String authorId, String clientOperationId);

    List<Post> findByStateOrderByCreatedAtDesc(
            PostState state
    );
}