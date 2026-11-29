package com.aresa.application.port.in;

import com.aresa.dto.FeedPageResponse;
import com.aresa.dto.PostResponse;
import java.util.List;

public interface FeedUseCase {
    List<PostResponse> getFeed(String userId);
    FeedPageResponse getFeedPage(String userId, String cursor, int size);
}