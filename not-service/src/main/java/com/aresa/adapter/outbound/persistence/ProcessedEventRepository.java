package com.aresa.adapter.outbound.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.core.model.ProcessedEvent;
import com.aresa.core.port.out.ProcessedEventStore;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, UUID>, ProcessedEventStore {
}
