package com.aresa.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.SavedPost;

public interface SavedPostRepository
        extends JpaRepository<SavedPost, String> {

    boolean existsByUserIdAndPostId(
            String userId,
            String postId
    );

    Optional<SavedPost> findByUserIdAndPostId(
            String userId,
            String postId
    );

    List<SavedPost>
    findByUserIdOrderByCreatedAtDesc(
            String userId
    );
}