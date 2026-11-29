package com.aresa.adapter.in.web.dto;

import com.aresa.domain.TargetType;

/**
 * Trạng thái đích của follow (CT-NET SetFollow: effectiveState + version).
 * followerCount là số người đang theo dõi đích; version chỉ có với đích USER (version của cặp).
 */
public record FollowStateResponse(
        TargetType targetType,
        String targetId,
        boolean following,
        long followerCount,
        @com.fasterxml.jackson.annotation.JsonFormat(shape = com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING)
        Long version) {
}
