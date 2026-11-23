package com.aresa.adapter.out.persistence.repository;

import com.aresa.application.port.out.ProcessedEventStore;
import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.domain.ProcessedEvent;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, String>, ProcessedEventStore {
}
