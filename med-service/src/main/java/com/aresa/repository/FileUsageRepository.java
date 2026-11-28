package com.aresa.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.FileUsage;

public interface FileUsageRepository extends JpaRepository<FileUsage, UUID> {

    Optional<FileUsage> findByOwnerServiceAndOperationIdAndPurpose(
            String ownerService, String operationId, String purpose);
}
