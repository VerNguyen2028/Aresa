package com.aresa.rec.application.port.out;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CandidateCvStore {
    record FileRef(UUID cvFileId, String cvFileVersion, String cvFileName,
                   String cvMimeType, long cvSizeBytes, Instant createdAt) {}
    record Content(FileRef file, byte[] bytes) {}

    List<FileRef> list(UUID owner);
    Optional<FileRef> find(UUID owner, UUID fileId);
    Optional<Content> content(UUID owner, UUID fileId, boolean includeArchived);
    boolean remove(UUID owner, UUID fileId);
    FileRef create(UUID owner, String name, String mimeType, byte[] content);
}
