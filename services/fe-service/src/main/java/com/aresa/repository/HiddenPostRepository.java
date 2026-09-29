package com.aresa.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.HiddenPost;

public interface HiddenPostRepository
        extends JpaRepository<HiddenPost, String> {

    boolean existsByUserIdAndPostId(
            String userId,
            String postId
    );

    Optional<HiddenPost> findByUserIdAndPostId(
            String userId,
            String postId
    );
}