package com.aresa.med.adapter.out.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.aresa.med.application.port.out.ObjectVersions;
import com.aresa.med.domain.model.ObjectVersion;

@Component
class JpaObjectVersions implements ObjectVersions {

    private final ObjectVersionJpa versions;
    private final FileObjectJpa files;

    JpaObjectVersions(ObjectVersionJpa versions, FileObjectJpa files) {
        this.versions = versions;
        this.files = files;
    }

    @Override
    public Optional<ObjectVersion> findById(UUID id) {
        return versions.findById(id).map(JpaObjectVersions::toDomain);
    }

    @Override
    public int countByFile(UUID fileId) {
        return Math.toIntExact(versions.countByFileObject_Id(fileId));
    }

    @Override
    public ObjectVersion save(ObjectVersion version) {
        if (version.id() != null) {
            throw new UnsupportedOperationException("Version bất biến, chỉ hỗ trợ tạo mới");
        }
        ObjectVersionEntity entity = new ObjectVersionEntity();
        entity.setFileObject(files.getReferenceById(version.fileId()));
        entity.setVersionNo(version.versionNo());
        entity.setBlobKey(version.blobKey());
        entity.setChecksumSha256(version.checksumSha256());
        entity.setSizeBytes(version.sizeBytes());
        entity.setContentType(version.contentType());
        ObjectVersionEntity saved = versions.save(entity);
        // cột file_id chỉ đọc chưa được nạp lại sau khi lưu, nên lấy fileId từ chính đối tượng vừa ghi
        return new ObjectVersion(saved.getId(), version.fileId(), saved.getVersionNo(), saved.getBlobKey(),
                saved.getChecksumSha256(), saved.getSizeBytes(), saved.getContentType());
    }

    private static ObjectVersion toDomain(ObjectVersionEntity e) {
        return new ObjectVersion(e.getId(), e.getFileId(), e.getVersionNo(), e.getBlobKey(),
                e.getChecksumSha256(), e.getSizeBytes(), e.getContentType());
    }
}
