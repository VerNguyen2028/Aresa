package com.aresa.common;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Base64;

import com.aresa.domain.exception.BadRequestException;

/** Cursor keyset (createdAt, id) Base64 URL-safe, cùng định dạng với cursor của bảng tin. */
public record Cursor(LocalDateTime at, String id) {

    public static String encode(LocalDateTime at, String id) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString((at + "|" + id).getBytes(StandardCharsets.UTF_8));
    }

    /** null/blank → null (trang đầu). Giá trị hỏng → 400. */
    public static Cursor decode(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            String[] parts = new String(Base64.getUrlDecoder().decode(raw),
                    StandardCharsets.UTF_8).split("\\|", -1);
            if (parts.length != 2 || parts[1].isBlank()) throw new IllegalArgumentException();
            return new Cursor(LocalDateTime.parse(parts[0]), parts[1]);
        } catch (RuntimeException e) {
            throw new BadRequestException("cursor không hợp lệ");
        }
    }

    /** true nếu (at,id) nằm sau cursor trong thứ tự giảm dần createdAt, id. */
    public boolean isAfter(LocalDateTime itemAt, String itemId) {
        return itemAt.isBefore(at) || (itemAt.isEqual(at) && itemId.compareTo(id) < 0);
    }
}
