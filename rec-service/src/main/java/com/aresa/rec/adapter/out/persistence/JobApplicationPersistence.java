package com.aresa.rec.adapter.out.persistence;

import com.aresa.rec.adapter.out.persistence.entity.ApplicantEntity;
import com.aresa.rec.adapter.out.persistence.entity.JobApplicationEntity;
import com.aresa.rec.adapter.out.persistence.entity.JobEntity;
import com.aresa.rec.application.dto.ApplicationExportRow;
import com.aresa.rec.application.dto.PageResponse;
import com.aresa.rec.application.port.out.JobApplications;
import com.aresa.rec.domain.model.ApplicationStatus;
import com.aresa.rec.domain.model.JobApplication;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

@Component
class JobApplicationPersistence implements JobApplications {
    private final JobApplicationRepository repository;
    private final EntityManager entityManager;

    JobApplicationPersistence(JobApplicationRepository repository, EntityManager entityManager) {
        this.repository = repository;
        this.entityManager = entityManager;
    }

    @Override
    public Optional<JobApplication> load(UUID id) {
        return repository.findById(id).map(JobApplicationEntity::toDomain);
    }

    @Override
    public Optional<JobApplication> lock(UUID id) {
        return repository.lock(id).map(JobApplicationEntity::toDomain);
    }

    @Override
    public Optional<JobApplication> findByApplicant_IdAndIdempotencyKey(UUID applicantId, String key) {
        return repository.findByApplicant_IdAndIdempotencyKey(applicantId, key).map(JobApplicationEntity::toDomain);
    }

    @Override
    public boolean existsByApplicant_CandidateUserIdAndJob_JobId(UUID candidateId, UUID jobId) {
        return repository.existsByApplicant_CandidateUserIdAndJob_JobId(candidateId, jobId);
    }

    @Override
    public boolean existsByApplicant_CandidateUserIdAndJob_JobIdAndStatusNot(UUID candidateId, UUID jobId, ApplicationStatus status) {
        return repository.existsByApplicant_CandidateUserIdAndJob_JobIdAndStatusNot(candidateId, jobId, status);
    }

    @Override
    public PageResponse<JobApplication> findForCandidate(UUID userId, int page, int size) {
        return JpaPages.result(repository.findByApplicant_CandidateUserId(userId, applicationPage(page, size)))
                .map(JobApplicationEntity::toDomain);
    }

    @Override
    public PageResponse<JobApplication> findForJob(UUID jobId, int page, int size) {
        return JpaPages.result(repository.findByJob_JobId(jobId, applicationPage(page, size)))
                .map(JobApplicationEntity::toDomain);
    }

    @Override
    public List<ApplicationExportRow> exportForJob(UUID jobId, boolean hiredOnly) {
        return repository.exportForJob(jobId, hiredOnly);
    }

    @Override
    public JobApplication store(JobApplication value) {
        var job = entityManager.getReference(JobEntity.class, value.getJob().getJobId());
        var applicant = entityManager.getReference(ApplicantEntity.class, value.getApplicant().getId());
        return repository.saveAndFlush(JobApplicationEntity.from(value, job, applicant)).toDomain();
    }

    private static PageRequest applicationPage(int page, int size) {
        return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "submittedAt", "id"));
    }
}
