package com.aresa.adapter.out.persistence.repository;

import com.aresa.application.port.out.SavedPostStore;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.domain.SavedPost;

public interface SavedPostRepository
        extends JpaRepository<SavedPost, String>, SavedPostStore {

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