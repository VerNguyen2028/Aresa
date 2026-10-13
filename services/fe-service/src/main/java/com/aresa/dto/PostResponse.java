package com.aresa.dto;

import java.time.LocalDateTime;
import com.aresa.entity.AudienceType;
import com.aresa.entity.Post;
import com.aresa.entity.PostState;

public record PostResponse(
        String id, String authorId, String body, PostState state,
        AudienceType audience, boolean edited,
        // Contract mục 2: V (uint64) là chuỗi thập phân trong JSON.
        @com.fasterxml.jackson.annotation.JsonFormat(shape = com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING)
        Long version,
        LocalDateTime publishedAt, LocalDateTime createdAt,
        String sourcePostId) {

    public static PostResponse from(Post post, AudienceType audience) {
        return from(post, audience, null);
    }
    public static PostResponse from(Post post, AudienceType audience, String sourcePostId) {
        return new PostResponse(post.getId(), post.getAuthorId(), post.getBody(),
                post.getState(), audience, post.isEdited(), post.getVersion(),
                post.getPublishedAt(), post.getCreatedAt(), sourcePostId);
    }
}
