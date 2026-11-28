package com.aresa.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aresa.dto.AbortFileUsageRequest;
import com.aresa.dto.FinalizeFileUsageRequest;
import com.aresa.entity.FileUsage;
import com.aresa.entity.UsageState;
import com.aresa.exception.ConflictException;
import com.aresa.repository.FileObjectRepository;
import com.aresa.repository.FileUsageRepository;
import com.aresa.repository.ObjectVersionRepository;

@ExtendWith(MockitoExtension.class)
class FileUsageServiceTest {

    @Mock
    private FileUsageRepository fileUsageRepository;

    @Mock
    private FileObjectRepository fileObjectRepository;

    @Mock
    private ObjectVersionRepository objectVersionRepository;

    private FileUsageService fileUsageService;

    @BeforeEach
    void setUp() {
        fileUsageService = new FileUsageService(fileUsageRepository, fileObjectRepository, objectVersionRepository);
    }

    @Test
    void finalizeUsage_throwsConflict_whenUsageAlreadyAborted() {
        UUID reservationId = UUID.randomUUID();
        FileUsage usage = new FileUsage();
        usage.setId(reservationId);
        usage.setUsageState(UsageState.ABORTED);

        FinalizeFileUsageRequest request = new FinalizeFileUsageRequest();
        request.setOwnerService("PRO");
        request.setOperationId("op-1");
        request.setReservationId(reservationId.toString());
        request.setResourceId("res-1");
        request.setOwnerOperationVersion("1");
        request.setCommitProofRef("proof-1");

        when(fileUsageRepository.findById(reservationId)).thenReturn(Optional.of(usage));

        assertThrows(ConflictException.class, () -> fileUsageService.finalizeUsage(request));
    }

    @Test
    void abort_createsTombstone_whenNoExistingReservation() {
        AbortFileUsageRequest request = new AbortFileUsageRequest();
        request.setOwnerService("PRO");
        request.setOperationId("op-never-reserved");
        request.setPurpose("PRIMARY_CV");
        request.setPayloadHash("hash-1");
        request.setOwnerOperationVersion("1");
        request.setAbortProofRef("proof-1");

        when(fileUsageRepository.findByOwnerServiceAndOperationIdAndPurpose("PRO", "op-never-reserved", "PRIMARY_CV"))
                .thenReturn(Optional.empty());
        when(fileUsageRepository.save(org.mockito.ArgumentMatchers.any(FileUsage.class)))
                .thenAnswer(invocation -> {
                    FileUsage u = invocation.getArgument(0);
                    u.setId(UUID.randomUUID());
                    return u;
                });

        var response = fileUsageService.abort(request);

        assertEquals("ABORTED", response.getUsageState());
    }
}
