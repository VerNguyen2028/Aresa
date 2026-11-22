package com.aresa.rec.entity;

import com.aresa.rec.model.ApplicationStatus;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "job_application", uniqueConstraints = @UniqueConstraint(name = "job_application_idempotency_uq", columnNames = {"applicant_id", "idempotency_key"}))
public class JobApplicationEntity {
    @Id @Column(nullable = false) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "job_id", nullable = false) private JobEntity job;
    @Column(name = "company_id", nullable = false) private UUID companyId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "applicant_id", nullable = false) private ApplicantEntity applicant;
    @Column(name = "idempotency_key", nullable = false, columnDefinition = "text") private String idempotencyKey;
    @Enumerated(EnumType.STRING) @Column(nullable = false, columnDefinition = "text") private ApplicationStatus status;
    @JdbcTypeCode(SqlTypes.JSON) @Column(name = "job_snapshot", nullable = false, columnDefinition = "jsonb") private String jobSnapshot;
    @JdbcTypeCode(SqlTypes.JSON) @Column(nullable = false, columnDefinition = "jsonb") private String answers;
    @Column(name = "cv_file_id") private UUID cvFileId;
    @Column(name = "cv_file_version", columnDefinition = "text") private String cvFileVersion;
    @Column(name = "cv_file_name", columnDefinition = "text") private String cvFileName;
    @Column(name = "cv_mime_type", columnDefinition = "text") private String cvMimeType;
    @Column(name = "cv_size_bytes") private Long cvSizeBytes;
    @Column(name = "is_shortlisted", nullable = false) private boolean shortlisted;
    @Column(name = "shortlisted_by_user_id") private UUID shortlistedByUserId;
    @Column(name = "shortlisted_at") private Instant shortlistedAt;
    @Column(name = "submitted_at", nullable = false) private Instant submittedAt;
    @Column(name = "withdrawn_at") private Instant withdrawnAt;
    @Column(name = "withdraw_reason", columnDefinition = "text") private String withdrawReason;
    @Version @Column(nullable = false) private Long version;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected JobApplicationEntity() {}

    public static JobApplicationEntity submit(JobEntity job, ApplicantEntity applicant, String key,
            String snapshot, String answers, UUID cvFileId, String cvVersion, String cvName,
            String cvMime, Long cvSize, Instant now) {
        var application = new JobApplicationEntity();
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

    public void status(ApplicationStatus value, Instant now) { status = value; updatedAt = now; }
    public UUID getId() { return id; }
    public JobEntity getJob() { return job; }
    public UUID getCompanyId() { return companyId; }
    public ApplicantEntity getApplicant() { return applicant; }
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
}
