package com.aresa.med.adapter.out.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.aresa.med.application.port.out.FileObjects;
import com.aresa.med.domain.model.FileObject;
import com.aresa.med.domain.model.FilePurpose;

/** Adapter ra: hiện thực cổng FileObjects bằng Spring Data JPA + PostgreSQL. */
@Component
class JpaFileObjects implements FileObjects {

    private final FileObjectJpa jpa;

    JpaFileObjects(FileObjectJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<FileObject> findById(UUID id) {
        return jpa.findById(id).map(JpaFileObjects::toDomain);
    }

    @Override
    public FileObject save(FileObject file) {
        FileObjectEntity entity;
        if (file.getId() == null) {
            entity = new FileObjectEntity();
            entity.setUploaderId(file.getUploaderId());
            entity.setPurpose(file.getPurpose().name());
            entity.setOwnerService(file.getOwnerService());
            entity.setClaimedSizeBytes(file.getClaimedSizeBytes());
        } else {
            entity = jpa.findById(file.getId())
                    .orElseThrow(() -> new IllegalStateException("File không tồn tại: " + file.getId()));
        }
        // chỉ các trường có thể thay đổi sau khi tạo
        entity.setStatus(file.getStatus());
        entity.setCurrentVersionId(file.getCurrentVersionId());
        entity.setDetectedMime(file.getDetectedMime());
        entity.setReasonCode(file.getReasonCode());
        return toDomain(jpa.save(entity));
    }

    private static FileObject toDomain(FileObjectEntity e) {
        return FileObject.restore(e.getId(), e.getUploaderId(), FilePurpose.parse(e.getPurpose()),
                e.getOwnerService(), e.getClaimedSizeBytes() == null ? 0L : e.getClaimedSizeBytes(),
                e.getStatus(), e.getCurrentVersionId(), e.getDetectedMime(), e.getReasonCode());
    }
}
