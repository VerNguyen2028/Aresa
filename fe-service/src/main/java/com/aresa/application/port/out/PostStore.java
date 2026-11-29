package com.aresa.application.port.out;

import com.aresa.domain.Post;
import com.aresa.domain.PostState;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PostStore {
    Optional<Post> findById(String id);
    List<Post> findAllById(Iterable<String> ids);
    Post save(Post post);
    Post saveAndFlush(Post post);
    void delete(Post post);
    Optional<Post> findByAuthorIdAndClientOperationId(String authorId, String operationId);
    List<Post> findByStateOrderByCreatedAtDesc(PostState state);
    List<Post> findFeedBatch(PostState state, LocalDateTime cursorAt, String cursorId, int limit);
}