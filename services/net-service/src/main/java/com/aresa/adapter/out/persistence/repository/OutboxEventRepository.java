package com.aresa.adapter.out.persistence.repository;

import com.aresa.application.port.out.OutboxStore;
import com.aresa.adapter.out.persistence.entity.OutboxEvent;
import java.util.Objects;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, String>, OutboxStore {
    @Override default OutboxEvent appendEvent(OutboxEvent event) {
        return save(Objects.requireNonNull(event));
    }
}
