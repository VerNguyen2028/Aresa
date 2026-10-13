package com.aresa.dto;

import java.time.LocalDateTime;

/**
 * Một mục trong danh sách đã lưu (UC-FE-09). Bài không còn truy cập được vẫn có mục placeholder
 * (available=false, post=null) và không tiết lộ tác giả/nội dung/lý do cụ thể (BR-FE-07, BR-FE-09).
 */
public record SavedPostItem(String postId, LocalDateTime savedAt, boolean available, PostResponse post) {
}
