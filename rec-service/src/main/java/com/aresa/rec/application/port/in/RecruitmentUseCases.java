package com.aresa.rec.application.port.in;

import com.aresa.rec.application.dto.*;
import com.aresa.rec.security.Actor;
import java.util.List;
import java.util.UUID;

public interface RecruitmentUseCases {
    PageResponse<JobResponse> publishedJobs(int page, int size);
    JobResponse publishedJob(UUID id);
    PageResponse<JobResponse> companyJobs(UUID companyId, Actor actor, int page, int size);
    PageResponse<JobResponse> companyJobs(UUID companyId, Actor actor, JobListing listing, int page, int size);
    JobResponse companyJob(UUID companyId, UUID jobId, Actor actor);
    void closeExpiredJobs();
    JobResponse createJob(UUID companyId, JobContentRequest request, Actor actor);
    JobResponse updateDraft(UUID id, JobContentRequest request, Actor actor);
    JobResponse publish(UUID id, VersionRequest request, Actor actor);
    JobResponse close(UUID id, VersionRequest request, Actor actor);
    JobResponse pause(UUID id, VersionRequest request, Actor actor);
    JobResponse reopen(UUID id, JobDeadlineRequest request, Actor actor);
    JobResponse renew(UUID id, JobDeadlineRequest request, Actor actor);
    JobResponse repost(UUID id, JobDeadlineRequest request, Actor actor);
    void deleteJob(UUID id, VersionRequest request, Actor actor);
    ApplicationResponse apply(UUID jobId, String key, ApplyRequest request, Actor actor);
    boolean alreadyApplied(UUID jobId, Actor actor);
    PageResponse<ApplicationResponse> myApplications(Actor actor, int page, int size);
    ApplicationResponse application(UUID id, Actor actor);
    PageResponse<ApplicationResponse> jobApplications(UUID jobId, Actor actor, int page, int size);
    List<ApplicationExportRow> exportJobApplications(UUID jobId, Actor actor, boolean hiredOnly);
    ApplicationResponse withdraw(UUID id, WithdrawRequest request, Actor actor);
    ApplicationResponse respondApproval(UUID id, CandidateDecisionRequest request, Actor actor);
    ApplicationResponse shortlist(UUID id, ShortlistRequest request, Actor actor);
    ApplicationResponse applicationStatus(UUID id, ApplicationStatusRequest request, Actor actor);
}
