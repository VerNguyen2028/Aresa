package com.aresa.rec.application.port.out;

import com.aresa.rec.dto.PageResponse;
import com.aresa.rec.entity.JobEntity;
import com.aresa.rec.model.JobStatus;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface Jobs {
    Optional<JobEntity> load(UUID id);
    Optional<JobEntity> findForApplication(UUID id);
    PageResponse<JobEntity> findPublished(Instant now, int page, int size);
    PageResponse<JobEntity> findByCompanyIdAndStatusNot(UUID companyId, JobStatus status, int page, int size);
    int closeExpired(Instant now);
    JobEntity store(JobEntity job);
}
