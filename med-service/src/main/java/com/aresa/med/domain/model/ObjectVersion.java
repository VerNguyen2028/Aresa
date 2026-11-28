package com.aresa.med.domain.model;

import java.util.UUID;

/**
 * Mỗi lần upload thành công tạo một version bất biến. Nơi dùng tệp (CV đã nộp, CV chính...) sẽ ghim vào
 * một version cụ thể nên đổi CV chính không đổi file đã nộp (AS-02).
 */
public record ObjectVersion(UUID id, UUID fileId, int versionNo, String blobKey, String checksumSha256,
        long sizeBytes, String contentType) {

    /** Version chưa được lưu (chưa có id). */
    public static ObjectVersion draft(UUID fileId, int versionNo, String blobKey, String checksumSha256,
            long sizeBytes, String contentType) {
        return new ObjectVersion(null, fileId, versionNo, blobKey, checksumSha256, sizeBytes, contentType);
    }
}
