package com.aresa.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.FollowEdge;
import com.aresa.entity.TargetType;

public interface FollowEdgeRepository
        extends JpaRepository<FollowEdge, String> {

    boolean existsByFollowerIdAndTargetTypeAndTargetId(
            String followerId,
            TargetType targetType,
            String targetId
    );

    Optional<FollowEdge>
    findByFollowerIdAndTargetTypeAndTargetId(
            String followerId,
            TargetType targetType,
            String targetId
    );

    long countByTargetTypeAndTargetId(TargetType targetType, String targetId);
}
