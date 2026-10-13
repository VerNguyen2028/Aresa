package com.aresa.entity;

import com.aresa.exception.BadRequestException;

public enum TargetType {
    USER,
    COMPANY;

    /**
     * SFS/Contract dùng member|company (CT-NET: MEMBER|COMPANY). Nhận không phân biệt hoa thường;
     * giữ "user" như bí danh để không phá client cũ. DB vẫn lưu USER/COMPANY.
     */
    public static TargetType parse(String raw) {
        if (raw == null) {
            throw new BadRequestException("type phải là member hoặc company");
        }
        return switch (raw.trim().toLowerCase(java.util.Locale.ROOT)) {
            case "member", "user" -> USER;
            case "company" -> COMPANY;
            default -> throw new BadRequestException("type phải là member hoặc company");
        };
    }
}
