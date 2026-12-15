package com.aresa.rec.adapter.out.persistence.entity;

import com.aresa.rec.domain.model.JobStatus;
import com.aresa.rec.domain.model.ReapplyPolicy;
import com.aresa.rec.domain.model.Job;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "job")
public class JobEntity {
    @Id @Column(name = "job_id", nullable = false) private UUID jobId;
    @Column(name = "original_job_id", updatable = false) private UUID originalJobId;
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

    public Job toDomain() {
        return new Job(new Job.State(
            jobId, originalJobId, companyId, createdByUserId,
            title, description, requirements,
            location, employmentType, workMode,
            skills, applicationDeadline, status,
            reapplyPolicy, screeningQuestions, publishedAt,
            closedAt, version, createdAt,
            updatedAt));
    }

    public static JobEntity from(Job value) {
        var state = value.state();
        var entity = new JobEntity();
        entity.jobId = state.jobId();
        entity.originalJobId = state.originalJobId();
        entity.companyId = state.companyId();
        entity.createdByUserId = state.createdByUserId();
        entity.title = state.title();
        entity.description = state.description();
        entity.requirements = state.requirements();
        entity.location = state.location();
        entity.employmentType = state.employmentType();
        entity.workMode = state.workMode();
        entity.skills = state.skills();
        entity.applicationDeadline = state.applicationDeadline();
        entity.status = state.status();
        entity.reapplyPolicy = state.reapplyPolicy();
        entity.screeningQuestions = state.screeningQuestions();
        entity.publishedAt = state.publishedAt();
        entity.closedAt = state.closedAt();
        entity.version = state.version();
        entity.createdAt = state.createdAt();
        entity.updatedAt = state.updatedAt();
        return entity;
    }
}
