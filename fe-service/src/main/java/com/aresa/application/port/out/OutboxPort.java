package com.aresa.application.port.out;

import java.util.Map;

public interface OutboxPort {
    void append(String type, String route, String aggregateId, long aggregateVersion,
                String causationId, Map<String, ?> payload);
}