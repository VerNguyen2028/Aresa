package com.aresa.feed.application.port.out;

import com.aresa.feed.domain.Feed.Comment;
import com.aresa.feed.domain.Feed.Post;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FeedStore {
    List<Post> posts(UUID viewer, UUID company, int offset, int limit);
    Optional<Post> post(UUID viewer, UUID post);
    void create(UUID id, UUID actor, UUID company, String name, String body);
    boolean update(UUID post, UUID actor, String body);
    boolean delete(UUID post, UUID actor);
    void react(UUID post, UUID actor, boolean liked);
    List<Comment> comments(UUID post, int offset, int limit);
    Comment comment(UUID post, UUID actor, String name, String body);
}
