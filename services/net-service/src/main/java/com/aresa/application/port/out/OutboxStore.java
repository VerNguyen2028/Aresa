package com.aresa.application.port.out;

import com.aresa.adapter.out.persistence.entity.OutboxEvent;

public interface OutboxStore {
    OutboxEvent appendEvent(OutboxEvent event);
}