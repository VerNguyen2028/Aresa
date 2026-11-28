package com.aresa.med.application.port.out;

import java.util.Optional;
import java.util.UUID;

import com.aresa.med.domain.model.ObjectVersion;

public interface ObjectVersions {
    Optional<ObjectVersion> findById(UUID id);

    int countByFile(UUID fileId);

    /** Chỉ hỗ trợ tạo mới (version bất biến). */
    ObjectVersion save(ObjectVersion version);
}
