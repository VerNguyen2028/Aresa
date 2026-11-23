package com.aresa.adapter.out.persistence.repository;

import java.util.List;
import java.time.LocalDateTime;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.domain.Post;
import com.aresa.domain.PostState;
import com.aresa.application.port.out.PostStore;
import org.springframework.data.domain.PageRequest;

public interface PostRepository
        extends JpaRepository<Post, String>, PostStore {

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

    default List<Post> findFeedBatch(PostState state, LocalDateTime cursorAt, String cursorId, int limit) {
        return findFeedBatch(state, cursorAt, cursorId, PageRequest.of(0, limit));
    }

    List<Post> findByStateOrderByCreatedAtDesc(
            PostState state
    );
}