package com.aresa.service;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.dto.CompleteUploadRequest;
import com.aresa.dto.CompleteUploadResponse;
import com.aresa.dto.CreateUploadRequest;
import com.aresa.dto.CreateUploadResponse;
import com.aresa.dto.FileRefDto;
import com.aresa.dto.GetFileStateResponse;
import com.aresa.dto.UploadGrantDto;
import com.aresa.entity.FileObject;
import com.aresa.entity.FileObjectStatus;
import com.aresa.entity.ObjectVersion;
import com.aresa.exception.BadRequestException;
import com.aresa.exception.ConflictException;
import com.aresa.exception.ResourceNotFoundException;
import com.aresa.repository.FileObjectRepository;
import com.aresa.repository.ObjectVersionRepository;

import lombok.RequiredArgsConstructor;

/**
 * CT-MED mục 8 — CreateUpload/CompleteUpload/GetFileState.
 *
 * SỬA LỖI so với bản trước: giới hạn CV phải đúng 5.000.000 byte thập
 * phân (baseline test 4.999.999/5.000.000/5.000.001), KHÔNG phải
 * 5*1024*1024 = 5.242.880. Avatar/cover/logo/featured/chatbot giữ
 * nguyên đơn vị MB thập phân cho nhất quán — "cần PO xác nhận trước
 * khóa schema production" như contract ghi, mình áp baseline này làm
 * mặc định.
 *
 * GAP: chưa có ClamAV/Tika/FFmpeg thật, chưa có Azure Blob SAS thật —
 * uploadGrant.url chỉ là placeholder; CompleteUpload chỉ kiểm lại size
 * rồi coi như scan pass (không có trạng thái QUARANTINED thật chạy
 * async, trả thẳng READY/REJECTED).
 */
@Service
@RequiredArgsConstructor
public class MediaUploadService {

    private static final Map<String, Long> MAX_SIZE_BYTES = Map.of(
            "CV", 5_000_000L,
            "PROFILE_PHOTO", 8_000_000L,
            "COMPANY_LOGO", 2_000_000L,
            "FEATURED", 100_000_000L,
            "CHATBOT_DOC", 10_000_000L
    );

    private final FileObjectRepository fileObjectRepository;
    private final ObjectVersionRepository objectVersionRepository;

    @Transactional
    public CreateUploadResponse createUpload(CreateUploadRequest request) {
        Long maxSize = MAX_SIZE_BYTES.get(request.getPurpose());
        if (maxSize == null) {
            throw new BadRequestException("purpose không hợp lệ: " + request.getPurpose());
        }
        if (request.getClaimedSize() > maxSize) {
            throw new BadRequestException(
                    "claimedSize vượt giới hạn cho purpose " + request.getPurpose()
                            + " (tối đa " + maxSize + " byte)");
        }

        FileObject fileObject = new FileObject();
        fileObject.setUploaderId(UUID.fromString("00000000-0000-0000-0000-000000000000")); // TODO: principal thật
        fileObject.setPurpose(request.getPurpose());
        fileObject.setOwnerService(request.getOwnerService());
        fileObject.setClaimedSizeBytes(request.getClaimedSize());
        fileObject.setStatus(FileObjectStatus.UPLOADING);
        FileObject saved = fileObjectRepository.save(fileObject);

        UUID uploadId = saved.getId(); // MVP: dùng chung fileId làm uploadId, chưa tách bảng upload_session

        // GIẢ ĐỊNH: SAS thật của Azure Blob chưa nối — url là placeholder theo đúng key.
        String placeholderUrl = "https://med.blob.core.windows.net/%s/%s/%s"
                .formatted(request.getPurpose(), request.getOwnerService(), saved.getId());

        return CreateUploadResponse.builder()
                .uploadId(uploadId)
                .fileId(saved.getId())
                .uploadGrant(UploadGrantDto.builder()
                        .url(placeholderUrl)
                        .expiresAt(OffsetDateTime.now().plusMinutes(15))
                        .build())
                .state(saved.getStatus().name())
                .build();
    }

    @Transactional
    public CompleteUploadResponse completeUpload(UUID uploadId, CompleteUploadRequest request) {
        FileObject fileObject = fileObjectRepository.findById(uploadId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy upload: " + uploadId));

        if (fileObject.getStatus() == FileObjectStatus.READY && fileObject.getCurrentVersionId() != null) {
            // Retry sau khi mất response (cùng idempotencyKey): trả lại kết quả cũ, không tạo version thứ hai.
            ObjectVersion current = objectVersionRepository.findById(fileObject.getCurrentVersionId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy version hiện tại của file"));
            return CompleteUploadResponse.builder()
                    .file(FileRefDto.builder()
                            .fileId(fileObject.getId())
                            .fileVersion(current.getId())
                            .sha256(current.getChecksumSha256())
                            .sizeBytes(current.getSizeBytes())
                            .build())
                    .state(fileObject.getStatus().name())
                    .build();
        }
        if (fileObject.getStatus() != FileObjectStatus.UPLOADING) {
            throw new ConflictException("File không ở trạng thái UPLOADING, không thể hoàn tất upload");
        }

        // MVP: chưa có storage thật để đọc lại actualSize -> tạm tin request.
        // Trong bản thật phải đọc size/checksum từ Azure Blob, KHÔNG tin client.
        Long maxSize = MAX_SIZE_BYTES.get(fileObject.getPurpose());

        int nextVersionNo = objectVersionRepository
                .findByFileObject_IdOrderByVersionNoDesc(uploadId).size() + 1;

        ObjectVersion version = new ObjectVersion();
        version.setFileObject(fileObject);
        version.setVersionNo(nextVersionNo);
        version.setBlobKey(fileObject.getPurpose() + "/" + fileObject.getOwnerService() + "/" + uploadId + "/v" + nextVersionNo);
        version.setChecksumSha256(request.getClientChecksum());
        // GAP: production phải đọc actualSize thật từ Azure Blob metadata,
        // không tin claimedSize của client. MVP tạm dùng lại claimedSize đã lưu.
        version.setSizeBytes(fileObject.getClaimedSizeBytes() == null ? 0L : fileObject.getClaimedSizeBytes());
        version.setContentType("application/octet-stream"); // GAP: chưa detect MIME thật qua Tika

        // MVP: chỉ kiểm lại size so với purpose limit (defense-in-depth so với CreateUpload).
        // GAP: chưa có ClamAV/Tika thật để quyết định REJECTED theo nội dung.
        boolean rejected = maxSize != null && version.getSizeBytes() > maxSize;

        if (rejected) {
            fileObject.setStatus(FileObjectStatus.REJECTED);
            fileObject.setReasonCode("SCAN_NOT_IMPLEMENTED_MVP");
            fileObjectRepository.save(fileObject);
            return CompleteUploadResponse.builder().state(fileObject.getStatus().name()).build();
        }

        ObjectVersion savedVersion = objectVersionRepository.save(version);
        fileObject.setStatus(FileObjectStatus.READY);
        fileObject.setCurrentVersionId(savedVersion.getId());
        fileObject.setDetectedMime(version.getContentType());
        FileObject savedFile = fileObjectRepository.save(fileObject);

        return CompleteUploadResponse.builder()
                .file(FileRefDto.builder()
                        .fileId(savedFile.getId())
                        .fileVersion(savedVersion.getId())
                        .sha256(savedVersion.getChecksumSha256())
                        .sizeBytes(savedVersion.getSizeBytes())
                        .build())
                .state(savedFile.getStatus().name())
                .build();
    }

    public GetFileStateResponse getFileState(UUID fileId) {
        FileObject fileObject = fileObjectRepository.findById(fileId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy file: " + fileId));

        long actualSize = 0;
        if (fileObject.getCurrentVersionId() != null) {
            actualSize = objectVersionRepository.findById(fileObject.getCurrentVersionId())
                    .map(ObjectVersion::getSizeBytes)
                    .orElse(0L);
        }

        return GetFileStateResponse.builder()
                .state(fileObject.getStatus().name())
                .actualSize(actualSize)
                .detectedMime(fileObject.getDetectedMime())
                .reasonCode(fileObject.getReasonCode())
                .build();
    }
}
