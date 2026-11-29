package com.aresa.dto;

/** Trạng thái đích của dấu lưu bài (UC-FE-10): PUT → saved=true, DELETE → saved=false. */
public record SavedStateResponse(String postId, boolean saved) {
}
