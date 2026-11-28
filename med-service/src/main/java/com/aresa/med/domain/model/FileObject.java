package com.aresa.med.domain.model;

import java.util.Objects;
import java.util.UUID;

import com.aresa.med.domain.exception.ConflictException;
import com.aresa.med.domain.exception.ValidationException;

/**
 * Aggregate root của tệp. Trạng thái: UPLOADING -> (QUARANTINED) -> READY | REJECTED; DELETING/DELETED dành cho
 * vòng đời xóa (chưa có endpoint). {@code currentVersionId} giữ UUID thô, không giữ đối tượng version.
 */
public final class FileObject {

    private static final String PLACEHOLDER_REJECT_REASON = "SCAN_NOT_IMPLEMENTED_MVP";

    private final UUID id;
    private final UUID uploaderId;
    private final FilePurpose purpose;
    private final String ownerService;
    private final long claimedSizeBytes;
    private FileObjectStatus status;
    private UUID currentVersionId;
    private String detectedMime;
    private String reasonCode;

    private FileObject(UUID id, UUID uploaderId, FilePurpose purpose, String ownerService, long claimedSizeBytes,
            FileObjectStatus status, UUID currentVersionId, String detectedMime, String reasonCode) {
        this.id = id;
        this.uploaderId = Objects.requireNonNull(uploaderId, "uploaderId");
        this.purpose = Objects.requireNonNull(purpose, "purpose");
        this.ownerService = ownerService;
        this.claimedSizeBytes = claimedSizeBytes;
        this.status = Objects.requireNonNull(status, "status");
        this.currentVersionId = currentVersionId;
        this.detectedMime = detectedMime;
        this.reasonCode = reasonCode;
    }

    /** Bắt đầu một lần upload: kiểm giới hạn dung lượng theo mục đích ngay từ đầu. */
    public static FileObject startUpload(UUID uploaderId, FilePurpose purpose, String ownerService,
            long claimedSizeBytes) {
        if (claimedSizeBytes < 0) {
            throw new ValidationException("claimedSize không được âm");
        }
        if (claimedSizeBytes > purpose.maxBytes()) {
            throw new ValidationException("claimedSize vượt giới hạn cho purpose " + purpose
                    + " (tối đa " + purpose.maxBytes() + " byte)");
        }
        return new FileObject(null, uploaderId, purpose, ownerService, claimedSizeBytes,
                FileObjectStatus.UPLOADING, null, null, null);
    }

    public static FileObject restore(UUID id, UUID uploaderId, FilePurpose purpose, String ownerService,
            long claimedSizeBytes, FileObjectStatus status, UUID currentVersionId, String detectedMime,
            String reasonCode) {
        return new FileObject(id, uploaderId, purpose, ownerService, claimedSizeBytes, status, currentVersionId,
                detectedMime, reasonCode);
    }

    /** Đã hoàn tất và đã có version hiện hành (dùng để trả lại kết quả cũ khi client gửi lại). */
    public boolean isCompleted() {
        return status == FileObjectStatus.READY && currentVersionId != null;
    }

    public void requireUploading() {
        if (status != FileObjectStatus.UPLOADING) {
            throw new ConflictException("File không ở trạng thái UPLOADING, không thể hoàn tất upload");
        }
    }

    public String blobKeyForVersion(int versionNo) {
        return purpose + "/" + ownerService + "/" + id + "/v" + versionNo;
    }

    /** Dung lượng vượt giới hạn mục đích (kiểm lại lúc hoàn tất, phòng thủ chiều sâu). */
    public boolean exceedsLimit(long sizeBytes) {
        return sizeBytes > purpose.maxBytes();
    }

    public void reject() {
        this.status = FileObjectStatus.REJECTED;
        this.reasonCode = PLACEHOLDER_REJECT_REASON;
    }

    public void markReady(UUID versionId, String mime) {
        this.status = FileObjectStatus.READY;
        this.currentVersionId = Objects.requireNonNull(versionId, "versionId");
        this.detectedMime = mime;
    }

    public UUID getId() { return id; }
    public UUID getUploaderId() { return uploaderId; }
    public FilePurpose getPurpose() { return purpose; }
    public String getOwnerService() { return ownerService; }
    public long getClaimedSizeBytes() { return claimedSizeBytes; }
    public FileObjectStatus getStatus() { return status; }
    public UUID getCurrentVersionId() { return currentVersionId; }
    public String getDetectedMime() { return detectedMime; }
    public String getReasonCode() { return reasonCode; }
}
