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

import com.aresa.dto.CompleteUploadRequest;
import com.aresa.dto.InitiateUploadRequest;
import com.aresa.entity.FileObject;
import com.aresa.entity.FileObjectStatus;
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
    void initiateUpload_throwsBadRequest_whenDeclaredSizeExceedsPurposeLimit() {
        InitiateUploadRequest request = new InitiateUploadRequest();
        request.setUploaderId(UUID.randomUUID());
        request.setPurpose("CV");
        request.setDeclaredMime("application/pdf");
        request.setDeclaredSizeBytes(10L * 1024 * 1024); // > 5MB limit cho CV

        assertThrows(BadRequestException.class, () -> mediaUploadService.initiateUpload(request));
    }

    @Test
    void completeUpload_marksReady_whenSizeWithinLimit() {
        UUID fileId = UUID.randomUUID();
        FileObject fileObject = new FileObject();
        fileObject.setId(fileId);
        fileObject.setUploaderId(UUID.randomUUID());
        fileObject.setPurpose("CV");
        fileObject.setStatus(FileObjectStatus.UPLOADING);

        CompleteUploadRequest request = new CompleteUploadRequest();
        request.setChecksumSha256("abc123");
        request.setSizeBytes(1024L);
        request.setContentType("application/pdf");

        when(fileObjectRepository.findById(fileId)).thenReturn(Optional.of(fileObject));
        when(objectVersionRepository.findByFileObject_IdOrderByVersionNoDesc(fileId)).thenReturn(List.of());
        when(objectVersionRepository.save(ArgumentMatchers.any())).thenAnswer(invocation -> {
            var version = invocation.getArgument(0, com.aresa.entity.ObjectVersion.class);
            version.setId(UUID.randomUUID());
            return version;
        });
        when(fileObjectRepository.save(ArgumentMatchers.any())).thenAnswer(invocation -> invocation.getArgument(0));

        var response = mediaUploadService.completeUpload(fileId, request);

        assertEquals(FileObjectStatus.READY.name(), response.getStatus());
    }
}
