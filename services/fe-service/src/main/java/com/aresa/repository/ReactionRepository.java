package com.aresa.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.Reaction;

public interface ReactionRepository
        extends JpaRepository<Reaction, String> {

    long countByPostIdAndReactionType(String postId, com.aresa.entity.ReactionType reactionType);

    Optional<Reaction>
    findByPostIdAndUserId(
            String postId,
            String userId
    );
}