package com.aresa.rec.application.port.out;

import com.aresa.rec.dto.PageResponse;
import com.aresa.rec.entity.JobApplicationEntity;
import com.aresa.rec.model.ApplicationStatus;
import java.util.Optional;
import java.util.UUID;

public interface JobApplications {
    Optional<JobApplicationEntity> load(UUID id);
    Optional<JobApplicationEntity> findByApplicant_IdAndIdempotencyKey(UUID applicantId, String key);
    boolean existsByApplicant_IdAndJob_JobId(UUID applicantId, UUID jobId);
    boolean existsByApplicant_IdAndJob_JobIdAndStatusNot(UUID applicantId, UUID jobId, ApplicationStatus status);
    PageResponse<JobApplicationEntity> findForCandidate(UUID userId, int page, int size);
    PageResponse<JobApplicationEntity> findForJob(UUID jobId, int page, int size);
    JobApplicationEntity store(JobApplicationEntity application);
}
