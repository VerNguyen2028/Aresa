package com.aresa.med.repository;

import com.aresa.med.domain.UsageTombstone;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsageTombstoneRepository extends JpaRepository<UsageTombstone, UUID> {
    boolean existsByOwnerServiceAndOperationIdAndUsagePurpose(String ownerService, String operationId, String usagePurpose);
}
