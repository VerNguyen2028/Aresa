package com.aresa.application.port.out;

import com.aresa.domain.Reaction;
import com.aresa.domain.ReactionType;
import java.util.Optional;

public interface ReactionStore {
    Optional<Reaction> findByPostIdAndUserId(String postId, String userId);
    long countByPostIdAndReactionType(String postId, ReactionType reactionType);
    Reaction saveAndFlush(Reaction reaction);
    void delete(Reaction reaction);
}