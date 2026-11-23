package com.aresa.adapter.out.persistence.repository;

import com.aresa.application.port.out.FollowStore;

import java.util.Objects;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.adapter.out.persistence.entity.FollowEdge;
import com.aresa.domain.TargetType;

public interface FollowEdgeRepository
        extends JpaRepository<FollowEdge, String>, FollowStore {

    boolean existsByFollowerIdAndTargetTypeAndTargetId(
            String followerId,
            TargetType targetType,
            String targetId
    );

    long countByTargetTypeAndTargetId(TargetType targetType, String targetId);

    Optional<FollowEdge>
    findByFollowerIdAndTargetTypeAndTargetId(
            String followerId,
            TargetType targetType,
            String targetId
    );

    @Override default FollowEdge saveFollowEdge(FollowEdge edge) {
        return saveAndFlush(Objects.requireNonNull(edge));
    }

    @Override default void deleteFollowEdge(FollowEdge edge) {
        delete(Objects.requireNonNull(edge));
    }

    @Override default void flushFollowEdges() {
        flush();
    }
}