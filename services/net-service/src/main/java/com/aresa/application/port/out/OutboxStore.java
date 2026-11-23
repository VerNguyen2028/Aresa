package com.aresa.application.port.out;

import com.aresa.domain.OutboxEvent;

public interface OutboxStore {
    OutboxEvent appendEvent(OutboxEvent event);
}