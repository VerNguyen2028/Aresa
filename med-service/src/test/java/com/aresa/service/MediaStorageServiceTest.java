package com.aresa.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.aresa.entity.FileObject;
import com.aresa.entity.FileObjectStatus;
import com.aresa.entity.ObjectVersion;
import com.aresa.exception.BadRequestException;
import com.aresa.exception.ForbiddenException;
import com.aresa.repository.FileObjectRepository;
import com.aresa.repository.ObjectVersionRepository;
import com.aresa.storage.LocalFilesystemStorageAdapter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MediaStorageServiceTest {

    @TempDir
    Path tempDir;

    @Mock
    private FileObjectRepository fileObjectRepository;

    @Mock
    private ObjectVersionRepository objectVersionRepository;

    private LocalFilesystemStorageAdapter storageAdapter;
    private MediaStorageService service;

    @BeforeEach
    void setUp() {
        storageAdapter = new LocalFilesystemStorageAdapter(tempDir);
        service = new MediaStorageService(fileObjectRepository, objectVersionRepository, storageAdapter);
    }

    @Test
    void storesCvPdfToBlobBackendAndRejectsPublicDownloadForPrivatePurpose() {
        UUID uploaderId = UUID.randomUUID();
        UUID fileId = UUID.randomUUID();
        UUID versionId = UUID.randomUUID();
        byte[] pdfBytes = "%PDF-1.7\nhello-cv".getBytes(StandardCharsets.US_ASCII);

        when(fileObjectRepository.save(any(FileObject.class))).thenAnswer(inv -> {
            FileObject obj = inv.getArgument(0);
            if (obj.getId() == null) {
                obj.setId(fileId);
            }
            return obj;
        });
        when(objectVersionRepository.findByFileObject_IdOrderByVersionNoDesc(fileId)).thenReturn(List.of());
        when(objectVersionRepository.save(any(ObjectVersion.class))).thenAnswer(inv -> {
            ObjectVersion v = inv.getArgument(0);
            v.setId(versionId);
            return v;
        });

        var stored = service.storeFile(uploaderId, "CV", "REC", "resume.pdf", pdfBytes);
        assertEquals("LOCAL_DISK", stored.storageProvider());
        assertEquals("application/pdf", stored.contentType());
        assertNotNull(stored.sha256());

        FileObject readyFile = new FileObject();
        readyFile.setId(fileId);
        readyFile.setUploaderId(uploaderId);
        readyFile.setPurpose("CV");
        readyFile.setOwnerService("REC");
        readyFile.setStatus(FileObjectStatus.READY);
        readyFile.setCurrentVersionId(versionId);
        readyFile.setFileName("resume.pdf");

        ObjectVersion version = new ObjectVersion();
        version.setId(versionId);
        version.setFileObject(readyFile);
        version.setVersionNo(1);
        version.setBlobKey("CV/REC/" + fileId + "/v1");
        version.setContentType("application/pdf");

        when(fileObjectRepository.findById(fileId)).thenReturn(Optional.of(readyFile));
        when(objectVersionRepository.findById(versionId)).thenReturn(Optional.of(version));

        assertThrows(ForbiddenException.class, () -> service.loadPublic(fileId));
        var internalLoaded = service.loadInternal(fileId);
        assertArrayEquals(pdfBytes, internalLoaded.bytes());
    }

    @Test
    void rejectsNonImageBytesForCompanyLogoPurpose() {
        assertThrows(BadRequestException.class, () ->
                service.storeFile(UUID.randomUUID(), "COMPANY_LOGO", "ORG", "fake.png", "not-an-image".getBytes()));
    }
}
