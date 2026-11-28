package com.aresa.med.application.port.out;

import java.util.Optional;
import java.util.UUID;

import com.aresa.med.domain.model.FileObject;

public interface FileObjects {
    Optional<FileObject> findById(UUID id);

    /** Tạo mới (id null) hoặc cập nhật trạng thái; trả về bản ghi đã có id. */
    FileObject save(FileObject file);
}
