package com.aresa.med.common;

/** DEV ONLY: lấy từ header X-User-Id. Thay bằng principal đã xác minh từ Gateway/IAM. */
public record Principal(String userId) {
    public static Principal of(String userId) { return new Principal(userId); }
}
