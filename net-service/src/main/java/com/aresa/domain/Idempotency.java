package com.aresa.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import com.aresa.application.exception.BadRequestException;

/** Chuẩn hóa idempotency key và băm payload đã chuẩn hóa (SHA-256) theo Contract mục 2. */
public final class Idempotency {

    public static final int MAX_KEY_LENGTH = 128;

    private Idempotency() {
    }

    /** Trống → null (không idempotent). Quá dài → 400. */
    public static String normalizeKey(String key) {
        if (key == null || key.isBlank()) {
            return null;
        }
        key = key.trim();
        if (key.length() > MAX_KEY_LENGTH) {
            throw new BadRequestException("Idempotency key tối đa " + MAX_KEY_LENGTH + " ký tự");
        }
        return key;
    }

    public static String hash(Object... parts) {
        StringBuilder sb = new StringBuilder();
        for (Object part : parts) {
            String v = part == null ? "" : part.toString();
            sb.append(v.length()).append(':').append(v).append('\u001f');
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(sb.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 không khả dụng", e);
        }
    }
}