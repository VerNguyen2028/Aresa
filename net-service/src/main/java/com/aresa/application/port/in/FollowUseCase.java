package com.aresa.application.port.in;

import com.aresa.application.model.FollowState;
import com.aresa.domain.FollowEdge;
import com.aresa.domain.TargetType;

public interface FollowUseCase {
    FollowEdge follow(String currentUserId, TargetType targetType, String targetId);
    void unfollow(String currentUserId, TargetType targetType, String targetId);
    FollowState state(String currentUserId, TargetType targetType, String targetId);
}