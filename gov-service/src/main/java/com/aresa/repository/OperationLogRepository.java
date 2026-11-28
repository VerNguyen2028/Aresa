package com.aresa.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.OperationLog;

public interface OperationLogRepository extends JpaRepository<OperationLog, UUID> {

    Optional<OperationLog> findByIdempotencyKey(String idempotencyKey);
}
