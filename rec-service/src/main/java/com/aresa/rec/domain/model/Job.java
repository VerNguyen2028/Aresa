package com.aresa.rec.domain.model;

import java.time.Instant;
import java.util.UUID;

public class Job {
    private UUID jobId;
    private UUID originalJobId;
    private UUID companyId;
    private UUID createdByUserId;
    private String title;
    private String description;
    private String requirements;
    private String location;
    private String employmentType;
    private String workMode;
    private String[] skills;
    private Instant applicationDeadline;
    private JobStatus status;
    private ReapplyPolicy reapplyPolicy;
    private String screeningQuestions;
    private Instant publishedAt;
    private Instant closedAt;
    private Long version;
    private Instant createdAt;
    private Instant updatedAt;

    protected Job() {}

    public static Job draft(UUID companyId, UUID userId, Instant now) {
        var job = new Job();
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
    public void pause(Instant now) { status = JobStatus.PAUSED; updatedAt = now; }
    public void reopen(Instant now) { status = JobStatus.PUBLISHED; closedAt = null; updatedAt = now; }
    public void postpone(Instant deadline, Instant now) { applicationDeadline = deadline; updatedAt = now; }
    public Job startNewRound(UUID userId, Instant now) {
        updatedAt = now;
        var copy = draft(companyId, userId, now);
        copy.originalJobId = recruitmentRootId();
        return copy;
    }
    public UUID recruitmentRootId() { return originalJobId == null ? jobId : originalJobId; }
    public void renew(Instant deadline, Instant now) {
        applicationDeadline = deadline;
        reopen(now);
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

    public Job(State state) {
        this.jobId = state.jobId();
        this.originalJobId = state.originalJobId();
        this.companyId = state.companyId();
        this.createdByUserId = state.createdByUserId();
        this.title = state.title();
        this.description = state.description();
        this.requirements = state.requirements();
        this.location = state.location();
        this.employmentType = state.employmentType();
        this.workMode = state.workMode();
        this.skills = state.skills();
        this.applicationDeadline = state.applicationDeadline();
        this.status = state.status();
        this.reapplyPolicy = state.reapplyPolicy();
        this.screeningQuestions = state.screeningQuestions();
        this.publishedAt = state.publishedAt();
        this.closedAt = state.closedAt();
        this.version = state.version();
        this.createdAt = state.createdAt();
        this.updatedAt = state.updatedAt();
    }

    public State state() {
        return new State(
            jobId, originalJobId, companyId, createdByUserId,
            title, description, requirements,
            location, employmentType, workMode,
            skills, applicationDeadline, status,
            reapplyPolicy, screeningQuestions, publishedAt,
            closedAt, version, createdAt,
            updatedAt);
    }

    public record State(
            UUID jobId, UUID originalJobId, UUID companyId, UUID createdByUserId,
            String title, String description, String requirements,
            String location, String employmentType, String workMode,
            String[] skills, Instant applicationDeadline, JobStatus status,
            ReapplyPolicy reapplyPolicy, String screeningQuestions, Instant publishedAt,
            Instant closedAt, Long version, Instant createdAt,
            Instant updatedAt) {}
}
