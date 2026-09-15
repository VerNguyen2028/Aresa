package com.aresa.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;

import org.junit.jupiter.api.Test;

class GatewayServiceTest {

    private final GatewayService gatewayService = new GatewayService(
            "http://pro", "http://msg", "http://not");

    @Test
    void getUpstreamHealthReturnsConfiguredServices() {
        assertEquals(Map.of("pro", "http://pro", "msg", "http://msg", "not", "http://not"),
                gatewayService.getUpstreamHealth());
    }

    @Test
    void proxyMessageRejectsUnknownService() {
        assertThrows(IllegalArgumentException.class,
                () -> gatewayService.proxyMessage("unknown", "user-1"));
    }
}