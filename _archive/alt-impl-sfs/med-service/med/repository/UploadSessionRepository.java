package com.aresa.med.repository;

import com.aresa.med.domain.UploadSession;
import com.aresa.med.domain.UploadStatus;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UploadSessionRepository extends JpaRepository<UploadSession, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from UploadSession s where s.id = :id")
    Optional<UploadSession> findByIdForUpdate(@Param("id") UUID id);

    Optional<UploadSession> findByIdAndUploaderId(UUID id, String uploaderId);

    List<UploadSession> findByStatusAndExpiresAtBefore(UploadStatus status, Instant before);
}
