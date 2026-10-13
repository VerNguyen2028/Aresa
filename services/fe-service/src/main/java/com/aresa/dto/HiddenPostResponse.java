package com.aresa.dto;

import java.time.LocalDateTime;

import com.aresa.entity.HiddenPost;

/** UC-FE-11: trả hidden. */
public record HiddenPostResponse(String postId, boolean hidden, String reason, LocalDateTime createdAt) {

    public static HiddenPostResponse from(HiddenPost h) {
        return new HiddenPostResponse(h.getPostId(), true, h.getReason(), h.getCreatedAt());
    }
}
