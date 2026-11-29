package com.aresa.application.port.in;

import com.aresa.dto.CreatePostRequest;
import com.aresa.dto.CreateRepostRequest;
import com.aresa.dto.PostResponse;
import com.aresa.dto.UpdatePostRequest;

public interface PostUseCase {
    PostResponse create(String userId, CreatePostRequest request, String idempotencyHeader);
    PostResponse get(String currentUserId, String postId);
    PostResponse repost(String userId, String sourcePostId, CreateRepostRequest request, String idempotencyHeader);
    PostResponse update(String userId, String postId, UpdatePostRequest request);
    void delete(String userId, String postId, Long expectedVersion);
}