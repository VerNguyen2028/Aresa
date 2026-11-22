package com.aresa.rec.adapter.out.persistence;

import com.aresa.rec.application.port.out.JobApplications;
import com.aresa.rec.dto.PageResponse;

import com.aresa.rec.entity.JobApplicationEntity;
import com.aresa.rec.model.ApplicationStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;

public interface JobApplicationRepository extends JpaRepository<JobApplicationEntity, UUID>, JobApplications {
    @EntityGraph(attributePaths = {"job", "applicant"})
    Page<JobApplicationEntity> findByApplicant_CandidateUserId(UUID userId, Pageable pageable);
    @EntityGraph(attributePaths = {"job", "applicant"})
    Page<JobApplicationEntity> findByJob_JobId(UUID jobId, Pageable pageable);
    Optional<JobApplicationEntity> findByApplicant_IdAndIdempotencyKey(UUID applicantId, String key);
    boolean existsByApplicant_IdAndJob_JobId(UUID applicantId, UUID jobId);
    boolean existsByApplicant_IdAndJob_JobIdAndStatusNot(UUID applicantId, UUID jobId, ApplicationStatus status);

    @Override
    default PageResponse<JobApplicationEntity> findForCandidate(UUID userId, int page, int size) {
        return JpaPages.result(findByApplicant_CandidateUserId(userId, applicationPage(page, size)));
    }

    @Override
    default PageResponse<JobApplicationEntity> findForJob(UUID jobId, int page, int size) {
        return JpaPages.result(findByJob_JobId(jobId, applicationPage(page, size)));
    }

    private static Pageable applicationPage(int page, int size) {
        return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "submittedAt", "id"));
    }

    @Override
    default JobApplicationEntity store(JobApplicationEntity value) {
        return saveAndFlush(value);
    }

    @Override
    default Optional<JobApplicationEntity> load(UUID id) {
        return findById(id);
    }
}
