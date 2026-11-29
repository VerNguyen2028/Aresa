package com.aresa.application.port.out;

import com.aresa.domain.HiddenPost;
import java.util.Optional;

public interface HiddenPostStore {
    boolean existsByUserIdAndPostId(String userId, String postId);
    Optional<HiddenPost> findByUserIdAndPostId(String userId, String postId);
    HiddenPost save(HiddenPost hiddenPost);
}