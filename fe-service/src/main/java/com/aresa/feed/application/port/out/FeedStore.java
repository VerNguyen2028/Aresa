package com.aresa.feed.application.port.out;

import com.aresa.feed.domain.Feed.Comment;
import com.aresa.feed.domain.Feed.Post;
import com.aresa.feed.domain.PostImage;
import com.aresa.feed.domain.ModerationPost;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FeedStore {
    List<Post> posts(UUID viewer, UUID company, UUID author, boolean withImage, int offset, int limit);
    Optional<Post> post(UUID viewer, UUID post);
    void create(UUID id, UUID actor, UUID company, String name, String body, PostImage image);
    Optional<PostImage> image(UUID post);
    boolean update(UUID post, UUID actor, String body);
    boolean delete(UUID post, UUID actor);
    Optional<ModerationPost> moderationPost(UUID post);
    void removeModeratedPost(UUID post);
    void react(UUID post, UUID actor, boolean liked);
    List<Comment> comments(UUID post, int offset, int limit);
    Comment comment(UUID post, UUID actor, String name, String body);
}
