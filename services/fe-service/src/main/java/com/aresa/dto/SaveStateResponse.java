package com.aresa.dto;

/** UC-FE-10: trả trạng thái đích (saved boolean), không toggle. */
public record SaveStateResponse(String postId, boolean saved) {}
