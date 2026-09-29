package com.aresa.repository;
import com.aresa.entity.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, String> {}
