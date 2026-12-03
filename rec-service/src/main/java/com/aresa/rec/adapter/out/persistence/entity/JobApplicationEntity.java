package com.aresa.rec.adapter.out.persistence.entity;

import com.aresa.rec.domain.model.ApplicationStatus;
import com.aresa.rec.domain.model.JobApplication;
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

    public JobApplication toDomain() {
        return new JobApplication(new JobApplication.State(
            id, job.toDomain(), companyId,
            applicant.toDomain(), idempotencyKey, status,
            jobSnapshot, answers, cvFileId,
            cvFileVersion, cvFileName, cvMimeType,
            cvSizeBytes, shortlisted, shortlistedByUserId,
            shortlistedAt, submittedAt, withdrawnAt,
            withdrawReason, version, updatedAt));
    }

    public static JobApplicationEntity from(JobApplication value, JobEntity job, ApplicantEntity applicant) {
        var state = value.state();
        var entity = new JobApplicationEntity();
        entity.id = state.id();
        entity.job = job;
        entity.companyId = state.companyId();
        entity.applicant = applicant;
        entity.idempotencyKey = state.idempotencyKey();
        entity.status = state.status();
        entity.jobSnapshot = state.jobSnapshot();
        entity.answers = state.answers();
        entity.cvFileId = state.cvFileId();
        entity.cvFileVersion = state.cvFileVersion();
        entity.cvFileName = state.cvFileName();
        entity.cvMimeType = state.cvMimeType();
        entity.cvSizeBytes = state.cvSizeBytes();
        entity.shortlisted = state.shortlisted();
        entity.shortlistedByUserId = state.shortlistedByUserId();
        entity.shortlistedAt = state.shortlistedAt();
        entity.submittedAt = state.submittedAt();
        entity.withdrawnAt = state.withdrawnAt();
        entity.withdrawReason = state.withdrawReason();
        entity.version = state.version();
        entity.updatedAt = state.updatedAt();
        return entity;
    }

    public UUID getId() { return id; }
}
