package com.aresa.feed.application;

import com.aresa.feed.application.port.out.FeedIdentity;
import com.aresa.feed.application.port.out.FeedStore;
import com.aresa.feed.domain.Feed.Comment;
import com.aresa.feed.domain.Feed.Page;
import com.aresa.feed.domain.Feed.Post;
import com.aresa.feed.domain.PostImage;
import com.aresa.feed.domain.ModerationPost;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FeedService {
    public static final int PAGE_SIZE = 20;
    private final FeedStore store;
    private final FeedIdentity identity;

    public FeedService(FeedStore store, FeedIdentity identity) {
        this.store = store;
        this.identity = identity;
    }

    public Page<Post> posts(UUID viewer, UUID company, UUID author, boolean withImage, int page) {
        return page(store.posts(viewer, company, author, withImage, page * PAGE_SIZE, PAGE_SIZE + 1));
    }

    public Post post(UUID viewer, UUID id) {
        return store.post(viewer, id).orElseThrow(NoSuchElementException::new);
    }

    public PostImage image(UUID id) {
        return store.image(id).orElseThrow(NoSuchElementException::new);
    }

    @Transactional
    public Post create(UUID actor, String token, UUID company, String body, PostImage image) {
        String account = identity.accountName(actor, token);
        String name = company == null ? account : identity.verifiedCompanyName(company, token);
        UUID id = UUID.randomUUID();
        store.create(id, actor, company, name, body.strip(), image);
        return post(actor, id);
    }

    @Transactional
    public Post update(UUID actor, String token, UUID id, String body) {
        var current = post(actor, id);
        identity.accountName(actor, token);
        if (current.own() && current.companyId() != null) {
            identity.verifiedCompanyName(current.companyId(), token);
        }
        if (!store.update(id, actor, body.strip())) throw new NoSuchElementException();
        return post(actor, id);
    }

    @Transactional
    public void delete(UUID actor, String token, UUID id) {
        identity.accountName(actor, token);
        if (!store.delete(id, actor)) throw new NoSuchElementException();
    }

    @Transactional
    public ModerationPost moderate(UUID postId, boolean remove) {
        if (remove) store.removeModeratedPost(postId);
        return store.moderationPost(postId).orElseThrow(NoSuchElementException::new);
    }

    @Transactional
    public Post react(UUID actor, String token, UUID id, boolean liked) {
        identity.accountName(actor, token);
        post(actor, id);
        store.react(id, actor, liked);
        return post(actor, id);
    }

    public Page<Comment> comments(UUID id, int page) {
        post(null, id);
        return page(store.comments(id, page * PAGE_SIZE, PAGE_SIZE + 1));
    }

    @Transactional
    public Comment comment(UUID actor, String token, UUID id, String body) {
        String name = identity.accountName(actor, token);
        post(actor, id);
        return store.comment(id, actor, name, body.strip());
    }

    private static <T> Page<T> page(List<T> items) {
        return new Page<>(items.stream().limit(PAGE_SIZE).toList(), items.size() > PAGE_SIZE);
    }
}
