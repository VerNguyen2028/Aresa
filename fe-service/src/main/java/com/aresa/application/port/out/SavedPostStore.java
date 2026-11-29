package com.aresa.application.port.out;

import com.aresa.domain.SavedPost;
import java.util.List;
import java.util.Optional;

public interface SavedPostStore {
    boolean existsByUserIdAndPostId(String userId, String postId);
    Optional<SavedPost> findByUserIdAndPostId(String userId, String postId);
    List<SavedPost> findByUserIdOrderByCreatedAtDesc(String userId);
    SavedPost save(SavedPost savedPost);
    void delete(SavedPost savedPost);
}