package com.aresa.adapter.out.persistence.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.adapter.out.persistence.entity.FollowEdge;
import com.aresa.domain.TargetType;

public interface FollowEdgeRepository
        extends JpaRepository<FollowEdge, String> {

    boolean existsByFollowerIdAndTargetTypeAndTargetId(
            String followerId,
            TargetType targetType,
            String targetId
    );

    long countByTargetTypeAndTargetId(TargetType targetType, String targetId);
    long countByFollowerIdAndTargetType(String followerId, TargetType targetType);

    Optional<FollowEdge>
    findByFollowerIdAndTargetTypeAndTargetId(
            String followerId,
            TargetType targetType,
            String targetId
    );

}
