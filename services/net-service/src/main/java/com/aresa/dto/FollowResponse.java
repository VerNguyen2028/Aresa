package com.aresa.dto;

/** UC-NET-09 / ORG-02: trả trạng thái đích và counter hiện hành, không lộ entity. */
public record FollowResponse(
        String targetType,
        String targetId,
        boolean following,
        long followerCount) {}
