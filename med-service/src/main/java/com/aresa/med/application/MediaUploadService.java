package com.aresa.med.application;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.med.application.port.in.CompleteUploadCommand;
import com.aresa.med.application.port.in.CompleteUploadResult;
import com.aresa.med.application.port.in.CreateUploadCommand;
import com.aresa.med.application.port.in.CreateUploadResult;
import com.aresa.med.application.port.in.FileRef;
import com.aresa.med.application.port.in.FileStateView;
import com.aresa.med.application.port.in.MediaUseCases;
import com.aresa.med.application.port.out.FileObjects;
import com.aresa.med.application.port.out.ObjectVersions;
import com.aresa.med.application.port.out.UploadGrants;
import com.aresa.med.domain.exception.NotFoundException;
import com.aresa.med.domain.model.FileObject;
import com.aresa.med.domain.model.ObjectVersion;
import com.aresa.med.domain.model.UploadGrant;

/**
 * Điều phối vòng đời upload tệp.
 *
 * <p>GAP còn lại (giữ như bản gốc): chưa có ClamAV/Tika thật, chưa đọc kích thước thật từ kho lưu trữ nên
 * hoàn tất upload tạm tin kích thước đã khai và coi như quét đạt; grant tải lên chỉ là placeholder.
 */
@Service
@Transactional
public class MediaUploadService implements MediaUseCases {

    private static final String UNKNOWN_MIME = "application/octet-stream"; // GAP: chưa nhận diện MIME thật

    private final FileObjects files;
    private final ObjectVersions versions;
    private final UploadGrants grants;

    public MediaUploadService(FileObjects files, ObjectVersions versions, UploadGrants grants) {
        this.files = files;
        this.versions = versions;
        this.grants = grants;
    }

    @Override
    public CreateUploadResult createUpload(CreateUploadCommand command) {
        FileObject saved = files.save(FileObject.startUpload(command.uploaderId(), command.purpose(),
                command.ownerService(), command.claimedSize()));
        UploadGrant grant = grants.issue(saved.getPurpose(), saved.getOwnerService(), saved.getId());
        // MVP: dùng chung fileId làm uploadId, chưa tách bảng upload_session
        return new CreateUploadResult(saved.getId(), saved.getId(), grant, saved.getStatus());
    }

    @Override
    public CompleteUploadResult completeUpload(UUID uploadId, CompleteUploadCommand command) {
        FileObject file = files.findById(uploadId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy upload: " + uploadId));

        if (file.isCompleted()) {
            // Gửi lại sau khi mất response: trả kết quả cũ, không tạo version thứ hai.
            ObjectVersion current = versions.findById(file.getCurrentVersionId())
                    .orElseThrow(() -> new NotFoundException("Không tìm thấy version hiện tại của file"));
            return new CompleteUploadResult(toRef(file.getId(), current), file.getStatus());
        }
        file.requireUploading();

        int versionNo = versions.countByFile(uploadId) + 1;
        // GAP: production phải đọc kích thước/checksum thật từ kho lưu trữ, không tin client.
        ObjectVersion draft = ObjectVersion.draft(uploadId, versionNo, file.blobKeyForVersion(versionNo),
                command.clientChecksum(), file.getClaimedSizeBytes(), UNKNOWN_MIME);

        if (file.exceedsLimit(draft.sizeBytes())) {
            file.reject();
            FileObject rejected = files.save(file);
            return new CompleteUploadResult(null, rejected.getStatus());
        }

        ObjectVersion savedVersion = versions.save(draft);
        file.markReady(savedVersion.id(), savedVersion.contentType());
        FileObject ready = files.save(file);
        return new CompleteUploadResult(toRef(ready.getId(), savedVersion), ready.getStatus());
    }

    @Override
    @Transactional(readOnly = true)
    public FileStateView getFileState(UUID fileId) {
        FileObject file = files.findById(fileId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy file: " + fileId));
        long actualSize = file.getCurrentVersionId() == null ? 0L
                : versions.findById(file.getCurrentVersionId()).map(ObjectVersion::sizeBytes).orElse(0L);
        return new FileStateView(file.getStatus(), actualSize, file.getDetectedMime(), file.getReasonCode());
    }

    private static FileRef toRef(UUID fileId, ObjectVersion version) {
        return new FileRef(fileId, version.id(), version.checksumSha256(), version.sizeBytes());
    }
}
