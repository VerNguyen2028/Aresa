package com.aresa.application.port.in;

import com.aresa.adapter.in.web.dto.FollowStateResponse;
import com.aresa.adapter.out.persistence.entity.FollowEdge;
import com.aresa.domain.TargetType;

public interface FollowUseCase {
    FollowEdge follow(String currentUserId, TargetType targetType, String targetId);
    void unfollow(String currentUserId, TargetType targetType, String targetId);
    FollowStateResponse state(String currentUserId, TargetType targetType, String targetId);
}