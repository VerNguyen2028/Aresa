package com.aresa.rec.application.port.out;

import com.aresa.rec.application.dto.PageResponse;
import com.aresa.rec.domain.model.Job;
import com.aresa.rec.domain.model.JobStatus;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface Jobs {
    Optional<Job> load(UUID id);
    Optional<Job> findPublicDetail(UUID id);
    Optional<Job> findForApplication(UUID id);
    PageResponse<Job> findPublished(Instant now, int page, int size);
    PageResponse<Job> findByCompanyIdAndStatusNot(UUID companyId, JobStatus status, int page, int size);
    PageResponse<Job> findCompanyListing(UUID companyId, boolean history, Instant now, int page, int size);
    int closeExpired(Instant now);
    Job store(Job job);
}
