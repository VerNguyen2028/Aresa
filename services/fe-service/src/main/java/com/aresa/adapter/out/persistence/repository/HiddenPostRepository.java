package com.aresa.adapter.out.persistence.repository;

import com.aresa.application.port.out.HiddenPostStore;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.domain.HiddenPost;

public interface HiddenPostRepository
        extends JpaRepository<HiddenPost, String>, HiddenPostStore {

    boolean existsByUserIdAndPostId(
            String userId,
            String postId
    );

    Optional<HiddenPost> findByUserIdAndPostId(
            String userId,
            String postId
    );
}