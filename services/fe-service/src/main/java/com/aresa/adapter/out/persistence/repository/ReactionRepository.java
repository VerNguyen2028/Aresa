package com.aresa.adapter.out.persistence.repository;

import com.aresa.adapter.out.persistence.entity.ReactionEntity;
import com.aresa.domain.ReactionType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReactionRepository extends JpaRepository<ReactionEntity, String> {
    long countByPostIdAndReactionType(String postId, ReactionType reactionType);
    Optional<ReactionEntity> findByPostIdAndUserId(String postId, String userId);
}
