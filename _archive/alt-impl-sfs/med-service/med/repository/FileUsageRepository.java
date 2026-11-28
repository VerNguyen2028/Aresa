package com.aresa.med.repository;

import com.aresa.med.domain.FileUsage;
import com.aresa.med.domain.UsageState;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FileUsageRepository extends JpaRepository<FileUsage, UUID> {

    Optional<FileUsage> findByOwnerServiceAndOperationIdAndUsagePurpose(String ownerService, String operationId, String usagePurpose);

    boolean existsByFileIdAndStateIn(UUID fileId, Collection<UsageState> states);

    /** Advisory lock theo transaction cho khóa operation (reserve/commit/release tuần tự). */
    @Query(value = "select 1 from (select pg_advisory_xact_lock(hashtext(:key))) t", nativeQuery = true)
    Integer lock(@Param("key") String key);
}
