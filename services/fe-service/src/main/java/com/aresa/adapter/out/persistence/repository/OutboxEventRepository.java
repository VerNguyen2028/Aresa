package com.aresa.adapter.out.persistence.repository;
import com.aresa.domain.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, String> {}
