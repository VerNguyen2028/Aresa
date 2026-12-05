package com.aresa.application.port.out;

import com.aresa.domain.FollowEdge;
import com.aresa.domain.TargetType;
import java.util.Optional;

public interface FollowStore {
    boolean existsByFollowerIdAndTargetTypeAndTargetId(String followerId, TargetType targetType, String targetId);
    long countByTargetTypeAndTargetId(TargetType targetType, String targetId);
    long countByFollowerIdAndTargetType(String followerId, TargetType targetType);
    Optional<FollowEdge> findByFollowerIdAndTargetTypeAndTargetId(String followerId, TargetType targetType, String targetId);
    FollowEdge saveFollowEdge(FollowEdge edge);
    void deleteFollowEdge(FollowEdge edge);
    void flushFollowEdges();
}
