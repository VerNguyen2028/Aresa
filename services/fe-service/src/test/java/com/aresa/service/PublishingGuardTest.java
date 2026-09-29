package com.aresa.service;

import com.aresa.exception.ServiceUnavailableException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PublishingGuardTest {
    @Test void defaultFailsClosed() {
        assertThrows(ServiceUnavailableException.class,
             () -> new PublishingGuard(false).beforePublish());
    }
    @Test void explicitLocalDemoOptIn() {
        assertDoesNotThrow(() -> new PublishingGuard(true).beforePublish());
    }
}
