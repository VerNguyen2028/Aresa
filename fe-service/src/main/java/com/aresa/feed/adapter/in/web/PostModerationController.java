package com.aresa.feed.adapter.in.web;

import com.aresa.feed.application.FeedService;
import com.aresa.feed.domain.ModerationPost;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.NoSuchElementException;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/internal/moderation/posts/{id}")
public class PostModerationController {
    private final FeedService feed;
    private final byte[] token;

    public PostModerationController(FeedService feed, @Value("${GOV_MODERATION_TOKEN:}") String token) {
        this.feed = feed;
        this.token = token.getBytes(StandardCharsets.UTF_8);
    }

    @GetMapping
    public ModerationPost post(@PathVariable UUID id,
            @RequestHeader(name = "X-Service-Token", required = false) String credential) {
        return moderate(id, credential, false);
    }

    @PutMapping
    public ModerationPost remove(@PathVariable UUID id,
            @RequestHeader(name = "X-Service-Token", required = false) String credential) {
        return moderate(id, credential, true);
    }

    private ModerationPost moderate(UUID id, String credential, boolean remove) {
        if (token.length < 32 || credential == null
                || !MessageDigest.isEqual(token, credential.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        try {
            return feed.moderate(id, remove);
        } catch (NoSuchElementException missing) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy bài viết.");
        }
    }
}
