package com.aresa.adapter.out.persistence.repository;

import com.aresa.adapter.out.persistence.entity.SavedPostEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SavedPostRepository extends JpaRepository<SavedPostEntity, String> {
    boolean existsByUserIdAndPostId(String userId, String postId);
    Optional<SavedPostEntity> findByUserIdAndPostId(String userId, String postId);
    List<SavedPostEntity> findByUserIdOrderByCreatedAtDesc(String userId);
}
