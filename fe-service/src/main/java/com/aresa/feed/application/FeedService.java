package com.aresa.feed.application;

import com.aresa.feed.adapter.out.amqp.FeedEventPublisher;
import com.aresa.feed.application.port.out.FeedIdentity;
import com.aresa.feed.application.port.out.FeedStore;
import com.aresa.feed.domain.Feed.Comment;
import com.aresa.feed.domain.Feed.Page;
import com.aresa.feed.domain.Feed.Post;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FeedService {
    public static final int PAGE_SIZE = 20;
    private final FeedStore store;
    private final FeedIdentity identity;
    private final FeedEventPublisher events;

    public FeedService(FeedStore store, FeedIdentity identity) {
        this(store, identity, null);
    }

    @Autowired
    public FeedService(FeedStore store, FeedIdentity identity, FeedEventPublisher events) {
        this.store = store;
        this.identity = identity;
        this.events = events;
    }

    public Page<Post> posts(UUID viewer, UUID company, int page) {
        return page(store.posts(viewer, company, page * PAGE_SIZE, PAGE_SIZE + 1));
    }

    public Post post(UUID viewer, UUID id) {
        return store.post(viewer, id).orElseThrow(NoSuchElementException::new);
    }

    @Transactional
    public Post create(UUID actor, String token, UUID company, String body) {
        return create(actor, token, company, body, null, null);
    }

    @Transactional
    public Post create(UUID actor, String token, UUID company, String body, String imageUrl, String imageAlt) {
        String account = identity.accountName(actor, token);
        String name = company == null ? account : identity.verifiedCompanyName(company, token);
        String authorLogoUrl = company == null ? "/svc/pro/api/v1/candidate-directory/" + actor + "/portrait" : null;
        UUID id = UUID.randomUUID();
        store.create(id, actor, company, name, authorLogoUrl, body.strip(), clean(imageUrl), clean(imageAlt));
        return post(actor, id);
    }

    @Transactional
    public Post update(UUID actor, String token, UUID id, String body) {
        return update(actor, token, id, body, null, null);
    }

    @Transactional
    public Post update(UUID actor, String token, UUID id, String body, String imageUrl, String imageAlt) {
        var current = post(actor, id);
        identity.accountName(actor, token);
        if (current.own() && current.companyId() != null) {
            identity.verifiedCompanyName(current.companyId(), token);
        }
        String resolvedUrl = imageUrl != null ? clean(imageUrl) : current.imageUrl();
        String resolvedAlt = imageAlt != null ? clean(imageAlt) : current.imageAlt();
        if (!store.update(id, actor, body.strip(), resolvedUrl, resolvedAlt)) throw new NoSuchElementException();
        return post(actor, id);
    }

    @Transactional
    public void delete(UUID actor, String token, UUID id) {
        identity.accountName(actor, token);
        if (!store.delete(id, actor)) throw new NoSuchElementException();
    }

    @Transactional
    public Post react(UUID actor, String token, UUID id, boolean liked) {
        String actorName = identity.accountName(actor, token);
        post(actor, id);
        boolean inserted = store.react(id, actor, liked);
        if (liked && inserted && events != null) {
            store.postAuthor(id).filter(authorId -> !authorId.equals(actor)).ifPresent(authorId ->
                    events.publish(UUID.randomUUID(), "feed.post.liked.v1", "PostLiked",
                            authorId, id, actorName + " đã thích bài viết của bạn"));
        }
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
        Comment saved = store.comment(id, actor, name, body.strip());
        if (events != null) {
            store.postAuthor(id).filter(authorId -> !authorId.equals(actor)).ifPresent(authorId ->
                    events.publish(saved.id(), "feed.post.commented.v1", "PostCommented",
                            authorId, id, name + " đã bình luận về bài viết của bạn"));
        }
        return saved;
    }

    private static String clean(String value) {
        if (value == null) return null;
        String trimmed = value.strip();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static <T> Page<T> page(List<T> items) {
        return new Page<>(items.stream().limit(PAGE_SIZE).toList(), items.size() > PAGE_SIZE);
    }
}
