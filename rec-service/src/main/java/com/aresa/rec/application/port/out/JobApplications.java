package com.aresa.rec.application.port.out;

import com.aresa.rec.application.dto.ApplicationExportRow;
import com.aresa.rec.application.dto.PageResponse;
import com.aresa.rec.domain.model.JobApplication;
import com.aresa.rec.domain.model.ApplicationStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JobApplications {
    Optional<JobApplication> load(UUID id);
    Optional<JobApplication> lock(UUID id);
    Optional<JobApplication> findByApplicant_IdAndIdempotencyKey(UUID applicantId, String key);
    boolean existsByApplicant_CandidateUserIdAndJob_JobId(UUID candidateId, UUID jobId);
    boolean existsByApplicant_CandidateUserIdAndJob_JobIdAndStatusNot(UUID candidateId, UUID jobId, ApplicationStatus status);
    PageResponse<JobApplication> findForCandidate(UUID userId, int page, int size);
    PageResponse<JobApplication> findForJob(UUID jobId, int page, int size);
    List<ApplicationExportRow> exportForJob(UUID jobId, boolean hiredOnly);
    JobApplication store(JobApplication application);
}
