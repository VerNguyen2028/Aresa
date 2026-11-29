package com.aresa.adapter.out.persistence.repository;

import com.aresa.adapter.out.persistence.entity.PostEntity;
import com.aresa.domain.PostState;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostRepository extends JpaRepository<PostEntity, String> {
    @Query("""
           SELECT p FROM PostEntity p WHERE p.state = :state AND
             (:cursorAt IS NULL OR p.createdAt < :cursorAt OR
                (p.createdAt = :cursorAt AND p.id < :cursorId))
           ORDER BY p.createdAt DESC, p.id DESC
           """)
    List<PostEntity> findFeedBatch(@Param("state") PostState state,
            @Param("cursorAt") LocalDateTime cursorAt,
            @Param("cursorId") String cursorId, Pageable pageable);

    Optional<PostEntity> findByAuthorIdAndClientOperationId(String authorId, String clientOperationId);

    default List<PostEntity> findFeedBatch(PostState state, LocalDateTime cursorAt, String cursorId, int limit) {
        return findFeedBatch(state, cursorAt, cursorId, PageRequest.of(0, limit));
    }

    List<PostEntity> findByStateOrderByCreatedAtDesc(PostState state);
}
