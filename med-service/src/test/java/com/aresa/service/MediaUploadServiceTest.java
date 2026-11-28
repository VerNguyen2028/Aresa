package com.aresa.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aresa.dto.CreateUploadRequest;
import com.aresa.entity.FileObject;
import com.aresa.exception.BadRequestException;
import com.aresa.repository.FileObjectRepository;
import com.aresa.repository.ObjectVersionRepository;

@ExtendWith(MockitoExtension.class)
class MediaUploadServiceTest {

    @Mock
    private FileObjectRepository fileObjectRepository;

    @Mock
    private ObjectVersionRepository objectVersionRepository;

    private MediaUploadService mediaUploadService;

    @BeforeEach
    void setUp() {
        mediaUploadService = new MediaUploadService(fileObjectRepository, objectVersionRepository);
    }

    @Test
    void createUpload_throwsBadRequest_whenClaimedSizeExceeds5MillionBytesForCv() {
        CreateUploadRequest request = new CreateUploadRequest();
        request.setPurpose("CV");
        request.setOwnerService("PRO");
        request.setResourceContext("ctx-1");
        request.setClaimedMime("application/pdf");
        request.setClaimedSize(5_000_001L); // đúng baseline biên tại 5.000.001

        assertThrows(BadRequestException.class, () -> mediaUploadService.createUpload(request));
    }

    @Test
    void createUpload_succeeds_whenClaimedSizeExactly5MillionBytesForCv() {
        CreateUploadRequest request = new CreateUploadRequest();
        request.setPurpose("CV");
        request.setOwnerService("PRO");
        request.setResourceContext("ctx-1");
        request.setClaimedMime("application/pdf");
        request.setClaimedSize(5_000_000L); // đúng baseline biên tại 5.000.000

        when(fileObjectRepository.save(ArgumentMatchers.any(FileObject.class)))
                .thenAnswer(invocation -> {
                    FileObject f = invocation.getArgument(0);
                    f.setId(UUID.randomUUID());
                    return f;
                });

        var response = mediaUploadService.createUpload(request);

        assertEquals("UPLOADING", response.getState());
    }
}
