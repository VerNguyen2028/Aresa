package com.aresa.dto;

import java.util.Map;

import com.aresa.entity.ReactionType;

/** Reaction hiện hành của người dùng trên bài và bộ đếm theo loại (UC-FE-12). */
public record ReactionResponse(String postId, ReactionType reactionType, Map<ReactionType, Long> counts) {
}
