package com.aresa.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.ProcessedEvent;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, String> {
}
