package com.aresa.dto;

import java.time.LocalDateTime;

import com.aresa.entity.SavedPost;

/**
 * BR-FE-09: bài mất quyền/đã xóa vẫn nằm trong danh sách đã lưu dưới dạng placeholder.
 * Placeholder KHÔNG chứa tác giả, nội dung hay metadata (BR-FE-07).
 */
public record SavedPostResponse(
        String postId,
        boolean available,
        String message,
        LocalDateTime savedAt,
        PostResponse post) {

    public static final String UNAVAILABLE_MESSAGE =
            "Nội dung này không còn khả dụng hoặc bạn không còn quyền xem";

    public static SavedPostResponse available(SavedPost saved, PostResponse post) {
        return new SavedPostResponse(saved.getPostId(), true, null, saved.getCreatedAt(), post);
    }

    public static SavedPostResponse unavailable(SavedPost saved) {
        return new SavedPostResponse(saved.getPostId(), false, UNAVAILABLE_MESSAGE,
                saved.getCreatedAt(), null);
    }
}
