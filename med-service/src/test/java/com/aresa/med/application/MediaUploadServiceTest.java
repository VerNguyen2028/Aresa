package com.aresa.med.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.aresa.med.application.port.in.CompleteUploadCommand;
import com.aresa.med.application.port.in.CompleteUploadResult;
import com.aresa.med.application.port.in.CreateUploadCommand;
import com.aresa.med.application.port.in.CreateUploadResult;
import com.aresa.med.application.port.in.FileStateView;
import com.aresa.med.application.port.out.FileObjects;
import com.aresa.med.application.port.out.ObjectVersions;
import com.aresa.med.application.port.out.UploadGrants;
import com.aresa.med.domain.exception.ConflictException;
import com.aresa.med.domain.exception.NotFoundException;
import com.aresa.med.domain.exception.ValidationException;
import com.aresa.med.domain.model.FileObject;
import com.aresa.med.domain.model.FileObjectStatus;
import com.aresa.med.domain.model.FilePurpose;
import com.aresa.med.domain.model.ObjectVersion;
import com.aresa.med.domain.model.UploadGrant;

/** Kiểm thử nghiệp vụ upload bằng cổng ra giả trong bộ nhớ (không Spring, không DB, không kho lưu trữ). */
class MediaUploadServiceTest {

    private static final UUID USER = UUID.randomUUID();

    private InMemoryFiles files;
    private InMemoryVersions versions;
    private MediaUploadService service;

    @BeforeEach
    void setUp() {
        files = new InMemoryFiles();
        versions = new InMemoryVersions();
        UploadGrants grants = (purpose, owner, id) -> new UploadGrant(
                "https://storage.test/" + purpose + "/" + owner + "/" + id, OffsetDateTime.now().plusMinutes(15));
        service = new MediaUploadService(files, versions, grants);
    }

    private CreateUploadResult create(FilePurpose purpose, long size) {
        return service.createUpload(new CreateUploadCommand(USER, purpose, "PRO", size));
    }

    private static CompleteUploadCommand complete() {
        return new CompleteUploadCommand("a".repeat(64), "key-1");
    }

    @Test
    void cvLimitIsDecimalFiveMegabytes() {
        assertEquals(FileObjectStatus.UPLOADING, create(FilePurpose.CV, 4_999_999L).state());
        assertEquals(FileObjectStatus.UPLOADING, create(FilePurpose.CV, 5_000_000L).state());
        assertThrows(ValidationException.class, () -> create(FilePurpose.CV, 5_000_001L));
    }

    @Test
    void eachPurposeHasItsOwnLimit() {
        assertEquals(2_000_000L, FilePurpose.COMPANY_LOGO.maxBytes());
        assertThrows(ValidationException.class, () -> create(FilePurpose.COMPANY_LOGO, 2_000_001L));
        assertEquals(FileObjectStatus.UPLOADING, create(FilePurpose.FEATURED, 100_000_000L).state());
    }

    @Test
    void unknownPurposeAndNegativeSizeAreRejected() {
        assertThrows(ValidationException.class, () -> FilePurpose.parse("VIDEO"));
        assertThrows(ValidationException.class, () -> FilePurpose.parse("cv"));
        assertEquals(FilePurpose.CV, FilePurpose.parse("CV"));
        assertThrows(ValidationException.class, () -> create(FilePurpose.CV, -1L));
    }

    @Test
    void createUploadReturnsGrantAndUsesFileIdAsUploadId() {
        CreateUploadResult result = create(FilePurpose.CV, 1_000L);

        assertEquals(result.fileId(), result.uploadId());
        assertTrue(result.grant().url().contains(result.fileId().toString()));
        assertNotNull(result.grant().expiresAt());
    }

    @Test
    void completeCreatesVersionOneAndMarksReady() {
        CreateUploadResult created = create(FilePurpose.CV, 1_234L);

        CompleteUploadResult done = service.completeUpload(created.uploadId(), complete());

        assertEquals(FileObjectStatus.READY, done.state());
        assertEquals(1_234L, done.file().sizeBytes());
        assertEquals(1, versions.items.size());
        assertEquals(1, versions.items.values().iterator().next().versionNo());
    }

    @Test
    void completeRetryReturnsSameVersionWithoutCreatingAnother() {
        CreateUploadResult created = create(FilePurpose.CV, 10L);
        CompleteUploadResult first = service.completeUpload(created.uploadId(), complete());

        CompleteUploadResult retry = service.completeUpload(created.uploadId(), complete());

        assertEquals(first.file().fileVersion(), retry.file().fileVersion());
        assertEquals(1, versions.items.size());
    }

    @Test
    void completeOnNonUploadingFileConflicts() {
        UUID id = UUID.randomUUID();
        files.items.put(id, FileObject.restore(id, USER, FilePurpose.CV, "PRO", 10L,
                FileObjectStatus.REJECTED, null, null, "SCAN_NOT_IMPLEMENTED_MVP"));

        assertThrows(ConflictException.class, () -> service.completeUpload(id, complete()));
    }

    @Test
    void completeUnknownUploadIsNotFound() {
        assertThrows(NotFoundException.class, () -> service.completeUpload(UUID.randomUUID(), complete()));
    }

    @Test
    void fileStateReportsSizeAfterCompletion() {
        CreateUploadResult created = create(FilePurpose.PROFILE_PHOTO, 777L);
        service.completeUpload(created.uploadId(), complete());

        FileStateView state = service.getFileState(created.fileId());

        assertEquals(FileObjectStatus.READY, state.state());
        assertEquals(777L, state.actualSize());
        assertEquals("application/octet-stream", state.detectedMime());
    }

    @Test
    void fileStateBeforeCompletionHasZeroSizeAndUnknownFileIsNotFound() {
        CreateUploadResult created = create(FilePurpose.CV, 5L);

        assertEquals(0L, service.getFileState(created.fileId()).actualSize());
        assertThrows(NotFoundException.class, () -> service.getFileState(UUID.randomUUID()));
    }

    // ---- cổng ra giả ----
    static class InMemoryFiles implements FileObjects {
        final Map<UUID, FileObject> items = new HashMap<>();

        @Override
        public Optional<FileObject> findById(UUID id) {
            return Optional.ofNullable(items.get(id));
        }

        @Override
        public FileObject save(FileObject f) {
            UUID id = f.getId() != null ? f.getId() : UUID.randomUUID();
            FileObject stored = FileObject.restore(id, f.getUploaderId(), f.getPurpose(), f.getOwnerService(),
                    f.getClaimedSizeBytes(), f.getStatus(), f.getCurrentVersionId(), f.getDetectedMime(),
                    f.getReasonCode());
            items.put(id, stored);
            return stored;
        }
    }

    static class InMemoryVersions implements ObjectVersions {
        final Map<UUID, ObjectVersion> items = new HashMap<>();

        @Override
        public Optional<ObjectVersion> findById(UUID id) {
            return Optional.ofNullable(items.get(id));
        }

        @Override
        public int countByFile(UUID fileId) {
            return (int) items.values().stream().filter(v -> v.fileId().equals(fileId)).count();
        }

        @Override
        public ObjectVersion save(ObjectVersion v) {
            ObjectVersion stored = new ObjectVersion(UUID.randomUUID(), v.fileId(), v.versionNo(), v.blobKey(),
                    v.checksumSha256(), v.sizeBytes(), v.contentType());
            items.put(stored.id(), stored);
            return stored;
        }
    }
}
