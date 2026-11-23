package com.aresa.adapter.out.persistence.repository;

import com.aresa.application.port.out.ReactionStore;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.domain.Reaction;

public interface ReactionRepository
        extends JpaRepository<Reaction, String>, ReactionStore {

    long countByPostIdAndReactionType(String postId, com.aresa.domain.ReactionType reactionType);

    Optional<Reaction>
    findByPostIdAndUserId(
            String postId,
            String userId
    );
}