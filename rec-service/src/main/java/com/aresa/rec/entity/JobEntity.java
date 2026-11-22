package com.aresa.rec.entity;

import com.aresa.rec.model.JobStatus;
import com.aresa.rec.model.ReapplyPolicy;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "job")
public class JobEntity {
    @Id @Column(name = "job_id", nullable = false) private UUID jobId;
    @Column(name = "company_id", nullable = false) private UUID companyId;
    @Column(name = "created_by_user_id", nullable = false) private UUID createdByUserId;
    @Column(nullable = false, columnDefinition = "text") private String title;
    @Column(columnDefinition = "text") private String description;
    @Column(columnDefinition = "text") private String requirements;
    @Column(columnDefinition = "text") private String location;
    @Column(name = "employment_type", columnDefinition = "text") private String employmentType;
    @Column(name = "work_mode", columnDefinition = "text") private String workMode;
    @JdbcTypeCode(SqlTypes.ARRAY) @Column(nullable = false, columnDefinition = "text[]") private String[] skills;
    @Column(name = "application_deadline") private Instant applicationDeadline;
    @Enumerated(EnumType.STRING) @Column(nullable = false, columnDefinition = "text") private JobStatus status;
    @Enumerated(EnumType.STRING) @Column(name = "reapply_policy", columnDefinition = "text") private ReapplyPolicy reapplyPolicy;
    @JdbcTypeCode(SqlTypes.JSON) @Column(name = "screening_questions", nullable = false, columnDefinition = "jsonb") private String screeningQuestions;
    @Column(name = "published_at") private Instant publishedAt;
    @Column(name = "closed_at") private Instant closedAt;
    @Version @Column(nullable = false) private Long version;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected JobEntity() {}

    public static JobEntity draft(UUID companyId, UUID userId, Instant now) {
        var job = new JobEntity();
        job.jobId = UUID.randomUUID();
        job.companyId = companyId;
        job.createdByUserId = userId;
        job.status = JobStatus.DRAFT;
        job.createdAt = now;
        job.updatedAt = now;
        return job;
    }

    public void content(String title, String description, String requirements, String location,
            String employmentType, String workMode, String[] skills, Instant deadline,
            ReapplyPolicy reapplyPolicy, String questions, Instant now) {
        this.title = title;
        this.description = description;
        this.requirements = requirements;
        this.location = location;
        this.employmentType = employmentType;
        this.workMode = workMode;
        this.skills = skills.clone();
        this.applicationDeadline = deadline;
        this.reapplyPolicy = reapplyPolicy;
        this.screeningQuestions = questions;
        this.updatedAt = now;
    }

    public void publish(Instant now) { status = JobStatus.PUBLISHED; publishedAt = now; closedAt = null; updatedAt = now; }
    public void close(Instant now) { status = JobStatus.CLOSED; closedAt = now; updatedAt = now; }
    public void renew(Instant deadline, Instant now) {
        applicationDeadline = deadline;
        status = JobStatus.PUBLISHED;
        closedAt = null;
        updatedAt = now;
    }
    public void delete(Instant now) { status = JobStatus.DELETED; updatedAt = now; }
    public UUID getJobId() { return jobId; }
    public UUID getCompanyId() { return companyId; }
    public UUID getCreatedByUserId() { return createdByUserId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getRequirements() { return requirements; }
    public String getLocation() { return location; }
    public String getEmploymentType() { return employmentType; }
    public String getWorkMode() { return workMode; }
    public String[] getSkills() { return skills.clone(); }
    public Instant getApplicationDeadline() { return applicationDeadline; }
    public JobStatus getStatus() { return status; }
    public ReapplyPolicy getReapplyPolicy() { return reapplyPolicy == null ? ReapplyPolicy.NEVER : reapplyPolicy; }
    public String getScreeningQuestions() { return screeningQuestions; }
    public Instant getPublishedAt() { return publishedAt; }
    public Instant getClosedAt() { return closedAt; }
    public Long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
