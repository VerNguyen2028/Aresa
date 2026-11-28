package com.aresa.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aresa.dto.CommandContextDto;
import com.aresa.entity.OperationLog;
import com.aresa.exception.IdempotencyConflictException;
import com.aresa.repository.OperationLogRepository;

@ExtendWith(MockitoExtension.class)
class IdempotencyServiceTest {

    @Mock
    private OperationLogRepository operationLogRepository;

    private IdempotencyService idempotencyService;

    @BeforeEach
    void setUp() {
        idempotencyService = new IdempotencyService(operationLogRepository);
    }

    @Test
    void begin_returnsEmpty_whenNewKey_soCallerProceedsWithBusinessLogic() {
        CommandContextDto ctx = new CommandContextDto();
        ctx.setOperationId(UUID.randomUUID().toString());
        ctx.setIdempotencyKey("key-1");
        ctx.setPayloadHash("hash-1");

        when(operationLogRepository.findByIdempotencyKey("key-1")).thenReturn(Optional.empty());

        Optional<OperationLog> result = idempotencyService.begin(ctx);

        assertTrue(result.isEmpty());
    }

    @Test
    void begin_returnsExistingLog_whenSameKeyAndSameHash_replay() {
        CommandContextDto ctx = new CommandContextDto();
        ctx.setOperationId(UUID.randomUUID().toString());
        ctx.setIdempotencyKey("key-1");
        ctx.setPayloadHash("hash-1");

        OperationLog existing = new OperationLog();
        existing.setIdempotencyKey("key-1");
        existing.setPayloadHash("hash-1");

        when(operationLogRepository.findByIdempotencyKey("key-1")).thenReturn(Optional.of(existing));

        Optional<OperationLog> result = idempotencyService.begin(ctx);

        assertTrue(result.isPresent());
        assertEquals("hash-1", result.get().getPayloadHash());
    }

    @Test
    void begin_throwsIdempotencyConflict_whenSameKeyDifferentHash() {
        CommandContextDto ctx = new CommandContextDto();
        ctx.setOperationId(UUID.randomUUID().toString());
        ctx.setIdempotencyKey("key-1");
        ctx.setPayloadHash("hash-NEW");

        OperationLog existing = new OperationLog();
        existing.setIdempotencyKey("key-1");
        existing.setPayloadHash("hash-OLD");

        when(operationLogRepository.findByIdempotencyKey("key-1")).thenReturn(Optional.of(existing));

        assertThrows(IdempotencyConflictException.class, () -> idempotencyService.begin(ctx));
    }
}
