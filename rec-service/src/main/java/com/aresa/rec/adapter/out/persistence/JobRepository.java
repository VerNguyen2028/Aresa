package com.aresa.rec.adapter.out.persistence;

import com.aresa.rec.application.port.out.Jobs;
import com.aresa.rec.dto.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import com.aresa.rec.entity.JobEntity;
import com.aresa.rec.model.JobStatus;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface JobRepository extends JpaRepository<JobEntity, UUID>, Jobs {
    @Query("select job from JobEntity job where job.status = com.aresa.rec.model.JobStatus.PUBLISHED "
            + "and (job.applicationDeadline is null or job.applicationDeadline > :now)")
    Page<JobEntity> findPublished(@Param("now") Instant now, Pageable pageable);
    Page<JobEntity> findByCompanyIdAndStatusNot(UUID companyId, JobStatus status, Pageable pageable);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update JobEntity job set job.status = com.aresa.rec.model.JobStatus.CLOSED, "
            + "job.closedAt = job.applicationDeadline, job.updatedAt = :now, job.version = job.version + 1 "
            + "where job.status = com.aresa.rec.model.JobStatus.PUBLISHED and job.applicationDeadline <= :now")
    int closeExpired(@Param("now") Instant now);

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select job from JobEntity job where job.jobId = :id")
    Optional<JobEntity> findForApplication(@Param("id") UUID id);

    @Override
    default PageResponse<JobEntity> findPublished(Instant now, int page, int size) {
        return JpaPages.result(findPublished(now, jobPage(page, size)));
    }

    @Override
    default PageResponse<JobEntity> findByCompanyIdAndStatusNot(UUID companyId, JobStatus status, int page, int size) {
        return JpaPages.result(findByCompanyIdAndStatusNot(companyId, status, jobPage(page, size)));
    }

    private static Pageable jobPage(int page, int size) {
        return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "updatedAt", "jobId"));
    }

    @Override
    default JobEntity store(JobEntity value) {
        return saveAndFlush(value);
    }

    @Override
    default Optional<JobEntity> load(UUID id) {
        return findById(id);
    }
}
