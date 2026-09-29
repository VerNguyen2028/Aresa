package com.aresa.dto;

import java.util.List;
public record FeedPageResponse(List<PostResponse> items, String nextCursor, boolean hasMore) {}
