package com.aresa.application.port.out;

import com.aresa.domain.PostAudience;
import java.util.Optional;

public interface PostAudienceStore {
    Optional<PostAudience> findByPostId(String postId);
    PostAudience save(PostAudience audience);
    void deleteByPostId(String postId);
}