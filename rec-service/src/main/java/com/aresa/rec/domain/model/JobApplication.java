package com.aresa.rec.domain.model;

import java.time.Instant;
import java.util.UUID;

public class JobApplication {
    private UUID id;
    private Job job;
    private UUID companyId;
    private Applicant applicant;
    private String idempotencyKey;
    private ApplicationStatus status;
    private String jobSnapshot;
    private String answers;
    private UUID cvFileId;
    private String cvFileVersion;
    private String cvFileName;
    private String cvMimeType;
    private Long cvSizeBytes;
    private boolean shortlisted;
    private UUID shortlistedByUserId;
    private Instant shortlistedAt;
    private Instant submittedAt;
    private Instant withdrawnAt;
    private String withdrawReason;
    private Long version;
    private Instant updatedAt;

    protected JobApplication() {}

    public static JobApplication submit(Job job, Applicant applicant, String key,
            String snapshot, String answers, UUID cvFileId, String cvVersion, String cvName,
            String cvMime, Long cvSize, Instant now) {
        var application = new JobApplication();
        application.id = UUID.randomUUID();
        application.job = job;
        application.companyId = job.getCompanyId();
        application.applicant = applicant;
        application.idempotencyKey = key;
        application.status = ApplicationStatus.SUBMITTED;
        application.jobSnapshot = snapshot;
        application.answers = answers;
        application.cvFileId = cvFileId;
        application.cvFileVersion = cvVersion;
        application.cvFileName = cvName;
        application.cvMimeType = cvMime;
        application.cvSizeBytes = cvSize;
        application.submittedAt = now;
        application.updatedAt = now;
        return application;
    }

    public void withdraw(String reason, Instant now) {
        status = ApplicationStatus.WITHDRAWN;
        withdrawnAt = now;
        withdrawReason = reason;
        shortlist(false, null, now);
    }

    public void shortlist(boolean value, UUID userId, Instant now) {
        shortlisted = value;
        shortlistedByUserId = value ? userId : null;
        shortlistedAt = value ? now : null;
        updatedAt = now;
    }

    public void acceptApproval(String updatedAnswers, Instant now) {
        if (updatedAnswers != null) {
            answers = updatedAnswers;
        }
        status = ApplicationStatus.ACCEPTED;
        updatedAt = now;
    }

    public void declineApproval(String updatedAnswers, String reason, Instant now) {
        if (updatedAnswers != null) {
            answers = updatedAnswers;
        }
        withdraw(reason, now);
    }

    public void status(ApplicationStatus value, Instant now) { status = value; updatedAt = now; }
    public UUID getId() { return id; }
    public Job getJob() { return job; }
    public UUID getCompanyId() { return companyId; }
    public Applicant getApplicant() { return applicant; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public ApplicationStatus getStatus() { return status; }
    public String getJobSnapshot() { return jobSnapshot; }
    public String getAnswers() { return answers; }
    public UUID getCvFileId() { return cvFileId; }
    public String getCvFileVersion() { return cvFileVersion; }
    public String getCvFileName() { return cvFileName; }
    public String getCvMimeType() { return cvMimeType; }
    public Long getCvSizeBytes() { return cvSizeBytes; }
    public boolean isShortlisted() { return shortlisted; }
    public UUID getShortlistedByUserId() { return shortlistedByUserId; }
    public Instant getShortlistedAt() { return shortlistedAt; }
    public Instant getSubmittedAt() { return submittedAt; }
    public Instant getWithdrawnAt() { return withdrawnAt; }
    public String getWithdrawReason() { return withdrawReason; }
    public Long getVersion() { return version; }
    public Instant getUpdatedAt() { return updatedAt; }

    public JobApplication(State state) {
        this.id = state.id();
        this.job = state.job();
        this.companyId = state.companyId();
        this.applicant = state.applicant();
        this.idempotencyKey = state.idempotencyKey();
        this.status = state.status();
        this.jobSnapshot = state.jobSnapshot();
        this.answers = state.answers();
        this.cvFileId = state.cvFileId();
        this.cvFileVersion = state.cvFileVersion();
        this.cvFileName = state.cvFileName();
        this.cvMimeType = state.cvMimeType();
        this.cvSizeBytes = state.cvSizeBytes();
        this.shortlisted = state.shortlisted();
        this.shortlistedByUserId = state.shortlistedByUserId();
        this.shortlistedAt = state.shortlistedAt();
        this.submittedAt = state.submittedAt();
        this.withdrawnAt = state.withdrawnAt();
        this.withdrawReason = state.withdrawReason();
        this.version = state.version();
        this.updatedAt = state.updatedAt();
    }

    public State state() {
        return new State(
            id, job, companyId,
            applicant, idempotencyKey, status,
            jobSnapshot, answers, cvFileId,
            cvFileVersion, cvFileName, cvMimeType,
            cvSizeBytes, shortlisted, shortlistedByUserId,
            shortlistedAt, submittedAt, withdrawnAt,
            withdrawReason, version, updatedAt);
    }

    public record State(
            UUID id, Job job, UUID companyId,
            Applicant applicant, String idempotencyKey, ApplicationStatus status,
            String jobSnapshot, String answers, UUID cvFileId,
            String cvFileVersion, String cvFileName, String cvMimeType,
            Long cvSizeBytes, boolean shortlisted, UUID shortlistedByUserId,
            Instant shortlistedAt, Instant submittedAt, Instant withdrawnAt,
            String withdrawReason, Long version, Instant updatedAt) {}
}
