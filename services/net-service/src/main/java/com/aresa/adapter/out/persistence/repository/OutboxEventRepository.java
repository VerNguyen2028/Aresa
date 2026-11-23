package com.aresa.adapter.out.persistence.repository;

import com.aresa.adapter.out.persistence.entity.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, String> {}
