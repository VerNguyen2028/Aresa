package com.aresa.application.port.in;

import com.aresa.domain.HiddenPost;
import com.aresa.domain.ReactionType;
import com.aresa.dto.ReactionResponse;
import com.aresa.dto.SavedPostPageResponse;
import com.aresa.dto.SavedStateResponse;

public interface EngagementUseCase {
    ReactionResponse react(String userId, String postId, ReactionType type);
    void removeReaction(String userId, String postId);
    SavedStateResponse savePost(String userId, String postId);
    SavedStateResponse unsavePost(String userId, String postId);
    HiddenPost hidePost(String userId, String postId, String reason);
    SavedPostPageResponse getSavedPosts(String userId, String cursor, int size);
}