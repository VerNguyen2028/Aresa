package com.aresa.med.domain.model;

import com.aresa.med.domain.exception.ValidationException;

/**
 * Mục đích dùng tệp và giới hạn dung lượng theo từng mục đích (đơn vị MB thập phân, theo SRS/contract:
 * CV 5.000.000 byte, không phải 5*1024*1024). Cần PO xác nhận trước khi khóa schema production.
 */
public enum FilePurpose {
    CV(5_000_000L),
    PROFILE_PHOTO(8_000_000L),
    COMPANY_LOGO(2_000_000L),
    FEATURED(100_000_000L),
    CHATBOT_DOC(10_000_000L);

    private final long maxBytes;

    FilePurpose(long maxBytes) {
        this.maxBytes = maxBytes;
    }

    public long maxBytes() {
        return maxBytes;
    }

    /** Khớp chính xác tên (phân biệt hoa thường) như bản gốc. */
    public static FilePurpose parse(String raw) {
        for (FilePurpose purpose : values()) {
            if (purpose.name().equals(raw)) {
                return purpose;
            }
        }
        throw new ValidationException("purpose không hợp lệ: " + raw);
    }
}
