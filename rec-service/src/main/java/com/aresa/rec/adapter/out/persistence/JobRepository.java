package com.aresa.rec.adapter.out.persistence;

import com.aresa.rec.application.port.out.Jobs;
import com.aresa.rec.application.dto.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import com.aresa.rec.adapter.out.persistence.entity.JobEntity;
import com.aresa.rec.domain.model.Job;
import com.aresa.rec.domain.model.JobStatus;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface JobRepository extends JpaRepository<JobEntity, UUID>, Jobs {
    @Query("select job from JobEntity job where job.jobId = :id and job.status in "
            + "(com.aresa.rec.domain.model.JobStatus.PUBLISHED, com.aresa.rec.domain.model.JobStatus.PAUSED, com.aresa.rec.domain.model.JobStatus.CLOSED)")
    Optional<JobEntity> findPublicDetailEntity(@Param("id") UUID id);

    @Query("select job from JobEntity job where job.status = com.aresa.rec.domain.model.JobStatus.PUBLISHED "
            + "and (job.applicationDeadline is null or job.applicationDeadline > :now)")
    Page<JobEntity> findPublished(@Param("now") Instant now, Pageable pageable);
    Page<JobEntity> findByCompanyIdAndStatusNot(UUID companyId, JobStatus status, Pageable pageable);

    @Query("""
            select job from JobEntity job where job.companyId = :companyId and
            ((:history = true and (
                job.status = com.aresa.rec.domain.model.JobStatus.CLOSED
                or (job.status = com.aresa.rec.domain.model.JobStatus.DELETED and job.closedAt is not null)
                or (job.status in (com.aresa.rec.domain.model.JobStatus.PUBLISHED, com.aresa.rec.domain.model.JobStatus.PAUSED)
                    and job.applicationDeadline <= :now)))
            or (:history = false and (
                job.status = com.aresa.rec.domain.model.JobStatus.DRAFT
                or (job.status in (com.aresa.rec.domain.model.JobStatus.PUBLISHED, com.aresa.rec.domain.model.JobStatus.PAUSED)
                    and (job.applicationDeadline is null or job.applicationDeadline > :now)))))
            order by case when :history = true then coalesce(job.closedAt, job.applicationDeadline) else job.updatedAt end desc,
                job.jobId desc
            """)
    Page<JobEntity> findCompanyListing(@Param("companyId") UUID companyId, @Param("history") boolean history,
            @Param("now") Instant now, Pageable pageable);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update JobEntity job set job.status = com.aresa.rec.domain.model.JobStatus.CLOSED, "
            + "job.closedAt = job.applicationDeadline, job.updatedAt = :now, job.version = job.version + 1 "
            + "where job.status in (com.aresa.rec.domain.model.JobStatus.PUBLISHED, com.aresa.rec.domain.model.JobStatus.PAUSED) "
            + "and job.applicationDeadline <= :now")
    int closeExpired(@Param("now") Instant now);

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select job from JobEntity job where job.jobId = :id")
    Optional<JobEntity> findForApplicationEntity(@Param("id") UUID id);

    @Override
    default PageResponse<Job> findPublished(Instant now, int page, int size) {
        return JpaPages.result(findPublished(now, jobPage(page, size))).map(JobEntity::toDomain);
    }

    @Override
    default PageResponse<Job> findByCompanyIdAndStatusNot(UUID companyId, JobStatus status, int page, int size) {
        return JpaPages.result(findByCompanyIdAndStatusNot(companyId, status, jobPage(page, size))).map(JobEntity::toDomain);
    }

    @Override
    default PageResponse<Job> findCompanyListing(UUID companyId, boolean history, Instant now, int page, int size) {
        return JpaPages.result(findCompanyListing(companyId, history, now, PageRequest.of(page, size)))
                .map(JobEntity::toDomain);
    }

    private static Pageable jobPage(int page, int size) {
        return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "updatedAt", "jobId"));
    }

    @Override
    default Job store(Job value) {
        return saveAndFlush(JobEntity.from(value)).toDomain();
    }

    @Override
    default Optional<Job> load(UUID id) {
        return findById(id).map(JobEntity::toDomain);
    }

    @Override
    default Optional<Job> findPublicDetail(UUID id) {
        return findPublicDetailEntity(id).map(JobEntity::toDomain);
    }

    @Override
    default Optional<Job> findForApplication(UUID id) {
        return findForApplicationEntity(id).map(JobEntity::toDomain);
    }
}
