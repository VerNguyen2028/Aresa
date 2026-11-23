package com.aresa.application.service;

import com.aresa.adapter.out.persistence.entity.IdempotencyRecord;
import com.aresa.domain.TargetType;
import com.aresa.adapter.in.web.dto.FollowStateResponse;
import com.aresa.application.exception.IdempotencyConflictException;
import com.aresa.application.port.out.IdempotencyStore;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IdempotencyServiceTest {
    @Mock IdempotencyStore records;

    private IdempotencyService service() {
        return new IdempotencyService(records, new ObjectMapper());
    }

    @Test void withoutKeyRunsCommandAndStoresNothing() {
        var result = service().execute("u1", "follow.set", "USER:u2", null, "h",
                FollowStateResponse.class,
                () -> new FollowStateResponse(TargetType.USER, "u2", true, 1, 2L));
        assertTrue(result.following());
        verifyNoInteractions(records);
    }

    @Test void firstCallRunsAndStoresThenRetryReplaysWithoutRunningAgain() {
        var stored = new java.util.concurrent.atomic.AtomicReference<IdempotencyRecord>();
        when(records.findByPrincipalIdAndActionAndTargetAndIdempotencyKey("u1", "follow.set", "USER:u2", "k"))
                .thenReturn(Optional.empty())
                .thenAnswer(i -> Optional.ofNullable(stored.get()));
        when(records.saveIdempotencyRecord(any(IdempotencyRecord.class))).thenAnswer(i -> {
            stored.set(i.getArgument(0));
            return i.getArgument(0);
        });
        AtomicInteger runs = new AtomicInteger();
        var svc = service();
        var first = svc.execute("u1", "follow.set", "USER:u2", "k", "h", FollowStateResponse.class,
                () -> { runs.incrementAndGet(); return new FollowStateResponse(TargetType.USER, "u2", true, 5, 3L); });
        var retry = svc.execute("u1", "follow.set", "USER:u2", "k", "h", FollowStateResponse.class,
                () -> { runs.incrementAndGet(); return new FollowStateResponse(TargetType.USER, "u2", false, 0, 9L); });
        assertEquals(1, runs.get());
        assertEquals(first, retry);
    }

    @Test void sameKeyDifferentPayloadIsConflict() {
        var record = new IdempotencyRecord();
        record.setRequestHash("original");
        record.setResponseJson("{}");
        when(records.findByPrincipalIdAndActionAndTargetAndIdempotencyKey("u1", "a", "t", "k"))
                .thenReturn(Optional.of(record));
        assertThrows(IdempotencyConflictException.class, () -> service().execute(
                "u1", "a", "t", "k", "different", FollowStateResponse.class,
                () -> fail("không được chạy lại")));
    }
}
