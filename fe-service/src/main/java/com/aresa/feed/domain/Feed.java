package com.aresa.feed.domain;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class Feed {
    private Feed() {}

    public record Post(UUID id, UUID companyId, String authorName, String body,
                       Instant publishedAt, long likes, long comments, boolean liked, boolean own,
                       String authorLogoUrl, String imageUrl, String imageAlt) {}

    public record Comment(UUID id, String authorName, String body, Instant createdAt) {}

    public record Page<T>(List<T> items, boolean hasMore) {}
}
