package com.aresa.med.domain.model;

import java.time.OffsetDateTime;

/** Quyền tải lên có thời hạn do kho lưu trữ cấp (không phải quyền tải xuống). */
public record UploadGrant(String url, OffsetDateTime expiresAt) {
}
