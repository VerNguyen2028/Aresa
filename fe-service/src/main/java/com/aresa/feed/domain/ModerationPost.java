package com.aresa.feed.domain;

import java.util.UUID;

public record ModerationPost(UUID postId, UUID authorId, UUID companyId, boolean removed) {}
