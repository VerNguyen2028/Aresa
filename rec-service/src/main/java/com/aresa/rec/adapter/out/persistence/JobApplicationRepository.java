package com.aresa.rec.adapter.out.persistence;


import com.aresa.rec.adapter.out.persistence.entity.JobApplicationEntity;
import com.aresa.rec.domain.model.ApplicationStatus;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface JobApplicationRepository extends JpaRepository<JobApplicationEntity, UUID> {
    @EntityGraph(attributePaths = {"job", "applicant"})
    Page<JobApplicationEntity> findByApplicant_CandidateUserId(UUID userId, Pageable pageable);
    @EntityGraph(attributePaths = {"job", "applicant"})
    Page<JobApplicationEntity> findByJob_JobId(UUID jobId, Pageable pageable);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select application from JobApplicationEntity application where application.id = :id")
    Optional<JobApplicationEntity> lock(@Param("id") UUID id);

    Optional<JobApplicationEntity> findByApplicant_IdAndIdempotencyKey(UUID applicantId, String key);
    boolean existsByApplicant_CandidateUserIdAndJob_JobId(UUID candidateId, UUID jobId);
    boolean existsByApplicant_CandidateUserIdAndJob_JobIdAndStatusNot(UUID candidateId, UUID jobId, ApplicationStatus status);
}
