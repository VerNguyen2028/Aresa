package com.aresa.application.service;

import com.aresa.common.Idempotency;
import com.aresa.domain.exception.BadRequestException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class IdempotencyTest {
    @Test void headerWinsOverBodyAndBlankMeansNoKey() {
        assertEquals("h", Idempotency.resolveKey("h", "b"));
        assertEquals("b", Idempotency.resolveKey(null, " b "));
        assertNull(Idempotency.resolveKey(" ", null));
    }

    @Test void tooLongKeyIsRejected() {
        assertThrows(BadRequestException.class, () -> Idempotency.resolveKey("x".repeat(129), null));
    }

    @Test void hashIsStableAndSensitiveToEveryPart() {
        assertEquals(Idempotency.hash("a", "b"), Idempotency.hash("a", "b"));
        assertNotEquals(Idempotency.hash("a", "b"), Idempotency.hash("a", "c"));
        assertNotEquals(Idempotency.hash("ab", "c"), Idempotency.hash("a", "bc"));
    }
}
