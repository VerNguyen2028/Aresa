package com.aresa.application.model;

import com.aresa.domain.TargetType;

public record FollowState(
        TargetType targetType,
        String targetId,
        boolean following,
        long followerCount,
        Long version) {}
