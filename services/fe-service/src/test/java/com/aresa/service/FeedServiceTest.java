package com.aresa.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class FeedServiceTest {

    private final FeedService feedService = new FeedService();

    @Test
    void getFeedUsesGuestWhenUserIdIsMissing() {
        List<Map<String, Object>> feed = feedService.getFeed(null);

        assertNotNull(feed);
        assertEquals(2, feed.size());
        assertEquals("guest", feed.get(0).get("author"));
    }

    @Test
    void getFeedUsesProvidedUserId() {
        List<Map<String, Object>> feed = feedService.getFeed("user-123");

        assertEquals("user-123", feed.get(0).get("author"));
        assertEquals("system", feed.get(1).get("author"));
    }
}