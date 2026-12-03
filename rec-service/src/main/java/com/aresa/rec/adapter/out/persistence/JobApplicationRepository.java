package com.aresa.rec.adapter.out.persistence;


import com.aresa.rec.adapter.out.persistence.entity.JobApplicationEntity;
import com.aresa.rec.domain.model.ApplicationStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;

public interface JobApplicationRepository extends JpaRepository<JobApplicationEntity, UUID> {
    @EntityGraph(attributePaths = {"job", "applicant"})
    Page<JobApplicationEntity> findByApplicant_CandidateUserId(UUID userId, Pageable pageable);
    @EntityGraph(attributePaths = {"job", "applicant"})
    Page<JobApplicationEntity> findByJob_JobId(UUID jobId, Pageable pageable);
    Optional<JobApplicationEntity> findByApplicant_IdAndIdempotencyKey(UUID applicantId, String key);
    boolean existsByApplicant_IdAndJob_JobId(UUID applicantId, UUID jobId);
    boolean existsByApplicant_IdAndJob_JobIdAndStatusNot(UUID applicantId, UUID jobId, ApplicationStatus status);
}
