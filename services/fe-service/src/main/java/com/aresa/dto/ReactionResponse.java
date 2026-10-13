package com.aresa.dto;

import java.time.LocalDateTime;

import com.aresa.entity.Reaction;
import com.aresa.entity.ReactionType;

/** DTO công khai: không lộ entity JPA ra API. */
public record ReactionResponse(
        String postId,
        String userId,
        ReactionType reactionType,
        LocalDateTime updatedAt) {

    public static ReactionResponse from(Reaction reaction) {
        return new ReactionResponse(reaction.getPostId(), reaction.getUserId(),
                reaction.getReactionType(), reaction.getUpdatedAt());
    }
}
