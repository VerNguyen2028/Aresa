package com.aresa.service;

import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.dto.CompleteUploadRequest;
import com.aresa.dto.FileStatusResponse;
import com.aresa.dto.InitiateUploadRequest;
import com.aresa.dto.UploadSessionResponse;
import com.aresa.entity.FileObject;
import com.aresa.entity.FileObjectStatus;
import com.aresa.entity.ObjectVersion;
import com.aresa.exception.BadRequestException;
import com.aresa.exception.ConflictException;
import com.aresa.exception.ResourceNotFoundException;
import com.aresa.repository.FileObjectRepository;
import com.aresa.repository.ObjectVersionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MediaUploadService {

    /**
     * Giới hạn theo purpose (§5.1.11). MVP giữ dạng hằng số trong code;
     * thiết kế SQL trước đó có bảng cấu hình purpose_limit riêng — nên
     * chuyển sang đó khi cần đổi giới hạn mà không redeploy.
     */
    private static final Map<String, Long> MAX_SIZE_BYTES = Map.of(
            "CV", 5L * 1024 * 1024,
            "PROFILE_PHOTO", 8L * 1024 * 1024,
            "COMPANY_LOGO", 2L * 1024 * 1024,
            "FEATURED", 100L * 1024 * 1024,
            "CHATBOT_DOC", 10L * 1024 * 1024
    );

    private final FileObjectRepository fileObjectRepository;
    private final ObjectVersionRepository objectVersionRepository;

    @Transactional
    public UploadSessionResponse initiateUpload(InitiateUploadRequest request) {
        Long maxSize = MAX_SIZE_BYTES.get(request.getPurpose());
        if (maxSize == null) {
            throw new BadRequestException("purpose không hợp lệ: " + request.getPurpose());
        }
        if (request.getDeclaredSizeBytes() > maxSize) {
            throw new BadRequestException(
                    "declaredSizeBytes vượt giới hạn cho purpose " + request.getPurpose()
                            + " (tối đa " + maxSize + " bytes)");
        }

        FileObject fileObject = new FileObject();
        fileObject.setUploaderId(request.getUploaderId());
        fileObject.setPurpose(request.getPurpose());
        fileObject.setStatus(FileObjectStatus.UPLOADING);
        FileObject saved = fileObjectRepository.save(fileObject);

        // SAS-scoped key: client chỉ được ghi vào đúng key này.
        String blobKey = "%s/%s/%s".formatted(
                request.getPurpose(), request.getUploaderId(), saved.getId());

        return UploadSessionResponse.builder()
                .fileId(saved.getId())
                .blobKey(blobKey)
                .maxSizeBytes(maxSize)
                .status(saved.getStatus().name())
                .build();
    }

    @Transactional
    public FileStatusResponse completeUpload(UUID fileId, CompleteUploadRequest request) {
        FileObject fileObject = fileObjectRepository.findById(fileId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy file: " + fileId));

        if (fileObject.getStatus() != FileObjectStatus.UPLOADING) {
            throw new ConflictException("File không ở trạng thái UPLOADING, không thể hoàn tất upload");
        }

        Long maxSize = MAX_SIZE_BYTES.get(fileObject.getPurpose());
        boolean overLimit = maxSize != null && request.getSizeBytes() > maxSize;

        // MVP: bỏ qua bước gọi ClamAV/Tika thật; chỉ kiểm tra lại size.
        // Upload/scan lỗi không gắn file vào tài nguyên chính -> chuyển REJECTED,
        // không tạo ObjectVersion, không set currentVersionId.
        if (overLimit) {
            fileObject.setStatus(FileObjectStatus.REJECTED);
            fileObject.setRejectionReason("Kích thước vượt giới hạn purpose " + fileObject.getPurpose());
            fileObjectRepository.save(fileObject);
            return toStatusResponse(fileObject);
        }

        int nextVersionNo = objectVersionRepository.findByFileObject_IdOrderByVersionNoDesc(fileId).size() + 1;

        ObjectVersion version = new ObjectVersion();
        version.setFileObject(fileObject);
        version.setVersionNo(nextVersionNo);
        version.setBlobKey(fileObject.getPurpose() + "/" + fileObject.getUploaderId() + "/" + fileId + "/v" + nextVersionNo);
        version.setChecksumSha256(request.getChecksumSha256());
        version.setSizeBytes(request.getSizeBytes());
        version.setContentType(request.getContentType());
        ObjectVersion savedVersion = objectVersionRepository.save(version);

        fileObject.setStatus(FileObjectStatus.READY);
        fileObject.setCurrentVersionId(savedVersion.getId());
        fileObjectRepository.save(fileObject);

        return toStatusResponse(fileObject);
    }

    public FileStatusResponse getStatus(UUID fileId) {
        FileObject fileObject = fileObjectRepository.findById(fileId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy file: " + fileId));
        return toStatusResponse(fileObject);
    }

    private FileStatusResponse toStatusResponse(FileObject fileObject) {
        return FileStatusResponse.builder()
                .fileId(fileObject.getId())
                .status(fileObject.getStatus().name())
                .currentVersionId(fileObject.getCurrentVersionId())
                .rejectionReason(fileObject.getRejectionReason())
                .updatedAt(fileObject.getUpdatedAt())
                .build();
    }
}
