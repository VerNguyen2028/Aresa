package com.aresa.med.repository;

import com.aresa.med.domain.FileObject;
import com.aresa.med.domain.FileStatus;
import com.aresa.med.domain.UsageState;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FileObjectRepository extends JpaRepository<FileObject, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from FileObject f where f.id = :id")
    Optional<FileObject> findByIdForUpdate(@Param("id") UUID id);

    List<FileObject> findByStatus(FileStatus status);

    @Query("select f.id from FileObject f where f.status = :ready and f.createdAt < :cutoff "
            + "and not exists (select u.id from FileUsage u where u.fileId = f.id and u.state in :active)")
    List<UUID> findOrphanIds(@Param("ready") FileStatus ready, @Param("cutoff") Instant cutoff,
                             @Param("active") Collection<UsageState> active);
}
