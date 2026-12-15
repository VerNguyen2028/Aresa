package com.aresa.rec.application;

import com.aresa.rec.application.port.in.RecruitmentUseCases;
import com.aresa.rec.application.port.out.*;

import com.aresa.rec.application.dto.*;
import com.aresa.rec.domain.model.*;
import com.aresa.rec.exception.BusinessException;
import com.aresa.rec.domain.model.*;
import com.aresa.rec.security.Actor;
import java.time.Instant;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Service
@Transactional(readOnly = true)
public class RecruitmentService implements RecruitmentUseCases {
    private final Jobs jobs;
    private final Applicants applicants;
    private final JobApplications applications;
    private final RecruitmentAccess org;
    private final JsonMapper mapper;
    private final CandidateCvStore cvs;
    private final InterviewEvents interviewEvents;
    private final InterviewEventDelivery notifications;

    public RecruitmentService(Jobs jobs, Applicants applicants,
            JobApplications applications, RecruitmentAccess org, JsonMapper mapper, CandidateCvStore cvs,
            InterviewEvents interviewEvents) {
        this(jobs, applicants, applications, org, mapper, cvs, interviewEvents, null);
    }

    @Autowired
    public RecruitmentService(Jobs jobs, Applicants applicants,
            JobApplications applications, RecruitmentAccess org, JsonMapper mapper, CandidateCvStore cvs,
            InterviewEvents interviewEvents, InterviewEventDelivery notifications) {
        this.jobs = jobs;
        this.applicants = applicants;
        this.applications = applications;
        this.org = org;
        this.mapper = mapper;
        this.cvs = cvs;
        this.interviewEvents = interviewEvents;
        this.notifications = notifications;
    }

    public PageResponse<JobResponse> publishedJobs(int page, int size) {
        validatePage(page, size);
        return jobs.findPublished(Instant.now(), page, size).map(this::jobResponse);
    }

    public JobResponse publishedJob(UUID id) {
        return jobs.findPublicDetail(id)
                .map(this::jobResponse)
                .orElseThrow(() -> missing("công việc"));
    }

    public PageResponse<JobResponse> companyJobs(UUID companyId, Actor actor, int page, int size) {
        org.requireRecruiter(companyId, actor);
        validatePage(page, size);
        return jobs.findByCompanyIdAndStatusNot(companyId, JobStatus.DELETED, page, size).map(this::jobResponse);
    }

    @Override
    public PageResponse<JobResponse> companyJobs(UUID companyId, Actor actor, JobListing listing, int page, int size) {
        if (listing == JobListing.ALL) return companyJobs(companyId, actor, page, size);
        org.requireRecruiter(companyId, actor);
        validatePage(page, size);
        return jobs.findCompanyListing(companyId, listing == JobListing.HISTORY, Instant.now(), page, size)
                .map(this::jobResponse);
    }

    @Override
    public JobResponse companyJob(UUID companyId, UUID jobId, Actor actor) {
        org.requireRecruiter(companyId, actor);
        var job = requireJob(jobId);
        if (!companyId.equals(job.getCompanyId())
                || job.getStatus() == JobStatus.DELETED && job.getClosedAt() == null) throw missing("công việc");
        return jobResponse(job);
    }

    @Transactional
    public void closeExpiredJobs() { jobs.closeExpired(Instant.now()); }

    @Transactional
    public JobResponse createJob(UUID companyId, JobContentRequest request, Actor actor) {
        org.requireRecruiter(companyId, actor);
        var job = Job.draft(companyId, actor.userId(), Instant.now());
        content(job, request);
        return jobResponse(jobs.store(job));
    }

    @Transactional
    public JobResponse updateDraft(UUID id, JobContentRequest request, Actor actor) {
        var job = requireJob(id);
        org.requireRecruiter(job.getCompanyId(), actor);
        version(job.getVersion(), request.version());
        if (job.getStatus() != JobStatus.DRAFT && (job.getStatus() != JobStatus.PAUSED || expired(job))) {
            throw conflict("Chỉ chỉnh sửa tin nháp hoặc tin đang tạm dừng còn hạn.");
        }
        content(job, request);
        return jobResponse(jobs.store(job));
    }

    @Transactional
    public JobResponse publish(UUID id, VersionRequest request, Actor actor) {
        var job = requireJob(id);
        org.requireRecruiter(job.getCompanyId(), actor);
        version(job.getVersion(), request.version());
        if (job.getStatus() != JobStatus.DRAFT) throw conflict("Chỉ có thể xuất bản tin nháp.");
        requireDescription(job);
        var now = Instant.now();
        futureDeadline(job.getApplicationDeadline());
        job.publish(now);
        return jobResponse(jobs.store(job));
    }

    @Transactional
    public JobResponse close(UUID id, VersionRequest request, Actor actor) {
        var job = requireJob(id);
        org.requireRecruiter(job.getCompanyId(), actor);
        version(job.getVersion(), request.version());
        if (job.getStatus() == JobStatus.DELETED) throw missing("công việc");
        if (job.getStatus() != JobStatus.CLOSED) {
            job.close(expired(job) ? job.getApplicationDeadline() : Instant.now());
            job = jobs.store(job);
        }
        return jobResponse(job);
    }

    @Override
    @Transactional
    public JobResponse pause(UUID id, VersionRequest request, Actor actor) {
        var job = managedJob(id, request.version(), actor);
        if (job.getStatus() != JobStatus.PUBLISHED || expired(job)) throw conflict("Chỉ tạm dừng tin đang tuyển còn hạn.");
        job.pause(Instant.now());
        return jobResponse(jobs.store(job));
    }

    @Override
    @Transactional
    public JobResponse reopen(UUID id, JobDeadlineRequest request, Actor actor) {
        var job = managedJob(id, request.version(), actor);
        if (job.getStatus() == JobStatus.CLOSED || expired(job)) {
            futureDeadline(request.applicationDeadline());
            requireDescription(job);
            job.renew(request.applicationDeadline(), Instant.now());
        } else {
            if (job.getStatus() != JobStatus.PAUSED) throw conflict("Chỉ mở lại tin tạm dừng hoặc đã đóng.");
            if (request.applicationDeadline() != null) throw badRequest("Dùng thao tác gia hạn để đổi hạn của tin tạm dừng.");
            requireDescription(job);
            job.reopen(Instant.now());
        }
        return jobResponse(jobs.store(job));
    }

    @Transactional
    public JobResponse renew(UUID id, JobDeadlineRequest request, Actor actor) {
        var job = managedJob(id, request.version(), actor);
        if (job.getStatus() == JobStatus.DRAFT) throw conflict("Chỉ gia hạn tin đang tuyển hoặc đã đóng.");
        futureDeadline(request.applicationDeadline());
        if (job.getApplicationDeadline() != null && !request.applicationDeadline().isAfter(job.getApplicationDeadline())) {
            throw badRequest("Hạn mới phải sau hạn tuyển dụng cũ.");
        }
        if (job.getStatus() == JobStatus.PAUSED && !expired(job)) {
            job.postpone(request.applicationDeadline(), Instant.now());
        } else {
            requireDescription(job);
            job.renew(request.applicationDeadline(), Instant.now());
        }
        return jobResponse(jobs.store(job));
    }

    @Transactional
    public JobResponse repost(UUID id, JobDeadlineRequest request, Actor actor) {
        var original = closedJob(id, request.version(), actor);
        futureDeadline(request.applicationDeadline());
        var now = Instant.now();
        // Keep the old posting and its applications as the history of that recruitment round.
        requireDescription(original);
        if (expired(original)) original.close(original.getApplicationDeadline());
        original.recordRepost(now);
        jobs.store(original);
        var copy = Job.draft(original.getCompanyId(), actor.userId(), now);
        copy.content(original.getTitle(), original.getDescription(), original.getRequirements(), original.getLocation(),
                original.getEmploymentType(), original.getWorkMode(), original.getSkills(), request.applicationDeadline(),
                original.getReapplyPolicy(), original.getScreeningQuestions(), now);
        copy.publish(now);
        return jobResponse(jobs.store(copy));
    }

    @Transactional
    public void deleteJob(UUID id, VersionRequest request, Actor actor) {
        var job = managedJob(id, request.version(), actor);
        var now = Instant.now();
        if (job.getClosedAt() == null && job.getPublishedAt() != null) {
            job.close(expired(job) ? job.getApplicationDeadline() : now);
        }
        job.delete(now);
        jobs.store(job);
    }

    private Job closedJob(UUID id, Long expectedVersion, Actor actor) {
        var job = managedJob(id, expectedVersion, actor);
        if (job.getStatus() != JobStatus.CLOSED && !expired(job)) {
            throw conflict("Chỉ thao tác này với tin đã đóng hoặc hết hạn.");
        }
        return job;
    }

    private Job managedJob(UUID id, Long expectedVersion, Actor actor) {
        var job = requireJob(id);
        org.requireRecruiter(job.getCompanyId(), actor);
        version(job.getVersion(), expectedVersion);
        if (job.getStatus() == JobStatus.DELETED) throw missing("công việc");
        return job;
    }

    private static void requireDescription(Job job) {
        if (job.getDescription() == null || job.getDescription().isBlank()) {
            throw badRequest("Cần mô tả công việc trước khi xuất bản.");
        }
    }

    private static void futureDeadline(Instant deadline) {
        if (deadline == null || !deadline.isAfter(Instant.now())) throw badRequest("Cần đặt hạn kết thúc tuyển dụng ở tương lai.");
    }

    private static boolean expired(Job job) {
        return (job.getStatus() == JobStatus.PUBLISHED || job.getStatus() == JobStatus.PAUSED)
                && job.getApplicationDeadline() != null
                && !job.getApplicationDeadline().isAfter(Instant.now());
    }

    @Transactional
    public ApplicationResponse apply(UUID jobId, String key, ApplyRequest request, Actor actor) {
        requireMember(actor);
        if (key == null || !key.matches("[A-Za-z0-9._:-]{1,128}")) throw badRequest("Idempotency-Key không hợp lệ.");
        validateApply(request);
        applicants.ensureApplicant(UUID.randomUUID(), actor.userId());
        var applicant = applicants.lockByCandidateUserId(actor.userId()).orElseThrow(() -> missing("ứng viên"));
        var previous = applications.findByApplicant_IdAndIdempotencyKey(applicant.getId(), key);
        if (previous.isPresent()) {
            var application = previous.get();
            if (!sameSubmission(application, jobId, request)) {
                throw conflict("Idempotency-Key đã được dùng cho nội dung hoặc công việc khác.");
            }
            return applicationResponse(application);
        }
        verifyCv(request, actor.userId());
        // Shared row lock lets concurrent applications proceed while closing a job waits for commits.
        var job = jobs.findForApplication(jobId).orElseThrow(() -> missing("công việc"));
        var now = Instant.now();
        if (job.getStatus() != JobStatus.PUBLISHED) throw conflict("Tin tuyển dụng không nhận hồ sơ.");
        if (job.getApplicationDeadline() != null && !job.getApplicationDeadline().isAfter(now)) {
            throw conflict("Đã hết hạn nhận hồ sơ.");
        }
        var company = org.requirePublicRecruiting(job.getCompanyId());
        if (hasBlockingApplication(job, actor.userId())) throw conflict("Bạn đã ứng tuyển công việc này.");
        var snapshot = mapper.valueToTree(jobResponse(job));
        var snapshotObject = (tools.jackson.databind.node.ObjectNode) snapshot;
        snapshotObject.put("companyName", company.name());
        var application = JobApplication.submit(job, applicant, key, mapper.writeValueAsString(snapshot),
                mapper.writeValueAsString(request.answers()), request.cvFileId(), request.cvFileVersion(),
                request.cvFileName(), request.cvMimeType(), request.cvSizeBytes(), now);
        return applicationResponse(applications.store(application));
    }

    public boolean alreadyApplied(UUID jobId, Actor actor) {
        requireMember(actor);
        var job = jobs.findPublicDetail(jobId).orElseThrow(() -> missing("công việc"));
        return hasBlockingApplication(job, actor.userId());
    }

    private boolean hasBlockingApplication(Job job, UUID candidateId) {
        return job.getReapplyPolicy() == ReapplyPolicy.AFTER_WITHDRAWAL
                ? applications.existsByApplicant_CandidateUserIdAndJob_JobIdAndStatusNot(candidateId, job.getJobId(), ApplicationStatus.WITHDRAWN)
                : applications.existsByApplicant_CandidateUserIdAndJob_JobId(candidateId, job.getJobId());
    }

    public PageResponse<ApplicationResponse> myApplications(Actor actor, int page, int size) {
        requireMember(actor);
        validatePage(page, size);
        return applications.findForCandidate(actor.userId(), page, size).map(this::applicationResponse);
    }

    public ApplicationResponse application(UUID id, Actor actor) {
        var application = requireApplication(id);
        if (!application.getApplicant().getCandidateUserId().equals(actor.userId())) {
            org.requireRecruiter(application.getCompanyId(), actor);
        }
        return applicationResponse(application);
    }

    public PageResponse<ApplicationResponse> jobApplications(UUID jobId, Actor actor, int page, int size) {
        var job = requireJob(jobId);
        org.requireRecruiter(job.getCompanyId(), actor);
        validatePage(page, size);
        return applications.findForJob(jobId, page, size).map(this::applicationResponse);
    }

    @Override
    public List<ApplicationExportRow> exportJobApplications(UUID jobId, Actor actor, boolean hiredOnly) {
        var job = requireJob(jobId);
        org.requireRecruiter(job.getCompanyId(), actor);
        return applications.exportForJob(jobId, hiredOnly);
    }

    @Transactional
    public ApplicationResponse withdraw(UUID id, WithdrawRequest request, Actor actor) {
        requireMember(actor);
        applicants.lockByCandidateUserId(actor.userId()).orElseThrow(() -> missing("hồ sơ ứng tuyển"));
        var application = requireApplication(id);
        if (!application.getApplicant().getCandidateUserId().equals(actor.userId())) {
            throw new BusinessException(403, "Chỉ ứng viên sở hữu hồ sơ được rút hồ sơ.");
        }
        version(application.getVersion(), request.version());
        if (application.getStatus() != ApplicationStatus.WITHDRAWN && terminal(application.getStatus())) {
            throw conflict("Không thể rút hồ sơ đã có kết quả cuối cùng.");
        }
        if (application.getStatus() != ApplicationStatus.WITHDRAWN) {
            application.withdraw(request.reason(), Instant.now());
            application = applications.store(application);
        }
        return applicationResponse(application);
    }

    @Transactional
    public ApplicationResponse respondApproval(UUID id, CandidateDecisionRequest request, Actor actor) {
        requireMember(actor);
        applicants.lockByCandidateUserId(actor.userId()).orElseThrow(() -> missing("hồ sơ ứng tuyển"));
        var application = requireApplication(id);
        if (!application.getApplicant().getCandidateUserId().equals(actor.userId())) {
            throw new BusinessException(403, "Chỉ ứng viên sở hữu hồ sơ được phản hồi phê duyệt.");
        }
        version(application.getVersion(), request.version());
        if (application.getStatus() != ApplicationStatus.APPROVED) {
            throw conflict("Chỉ có thể phản hồi đơn ứng tuyển đã được doanh nghiệp phê duyệt.");
        }
        var now = Instant.now();
        String updatedAnswers = application.getAnswers();
        JsonNode root = mapper.readTree(updatedAnswers != null ? updatedAnswers : "{}");
        if (root instanceof tools.jackson.databind.node.ObjectNode obj) {
            var decisionNode = obj.putObject("candidateDecision");
            decisionNode.put("accepted", request.accepted());
            decisionNode.put("decidedAt", now.toString());
            if (request.reason() != null && !request.reason().isBlank()) {
                decisionNode.put("reason", request.reason().strip());
            }
            updatedAnswers = mapper.writeValueAsString(obj);
        }
        if (request.accepted()) {
            application.acceptApproval(updatedAnswers, now);
        } else {
            String reason = (request.reason() != null && !request.reason().isBlank())
                    ? request.reason().strip()
                    : "Ứng viên từ chối phê duyệt.";
            application.declineApproval(updatedAnswers, reason, now);
        }
        var saved = applications.store(application);
        if (notifications != null && saved.getJob() != null && saved.getJob().getCreatedByUserId() != null) {
            String jobTitle = saved.getJob().getTitle() != null ? saved.getJob().getTitle() : "tin tuyển dụng";
            String title = request.accepted()
                    ? "Ứng viên đã đồng ý nhận việc cho vị trí " + jobTitle
                    : "Ứng viên đã từ chối đề nghị phê duyệt cho vị trí " + jobTitle;
            notifications.publishAsyncBestEffort(saved.getJob().getCreatedByUserId(), saved.getId(),
                    "CandidateApprovalResponded", title);
        }
        return applicationResponse(saved);
    }

    @Transactional
    public ApplicationResponse shortlist(UUID id, ShortlistRequest request, Actor actor) {
        var application = recruiterApplication(id, actor);
        version(application.getVersion(), request.version());
        if (terminal(application.getStatus())) throw conflict("Hồ sơ đã kết thúc không thể đổi danh sách chọn.");
        application.shortlist(request.shortlisted(), actor.userId(), Instant.now());
        return applicationResponse(applications.store(application));
    }

    @Transactional
    public ApplicationResponse applicationStatus(UUID id, ApplicationStatusRequest request, Actor actor) {
        var application = recruiterApplication(id, actor);
        version(application.getVersion(), request.version());
        var before = application.getStatus();
        var after = request.status();
        if (before != after) {
            boolean allowed = switch (before) {
                case SUBMITTED -> Set.of(ApplicationStatus.REVIEWING, ApplicationStatus.INTERVIEW, ApplicationStatus.APPROVED, ApplicationStatus.REJECTED).contains(after);
                case REVIEWING -> Set.of(ApplicationStatus.INTERVIEW, ApplicationStatus.APPROVED, ApplicationStatus.HIRED, ApplicationStatus.REJECTED).contains(after);
                case INTERVIEW -> Set.of(ApplicationStatus.APPROVED, ApplicationStatus.HIRED, ApplicationStatus.REJECTED).contains(after);
                case APPROVED -> Set.of(ApplicationStatus.REJECTED).contains(after);
                default -> false;
            };
            if (!allowed) throw conflict("Chuyển trạng thái hồ sơ không hợp lệ.");
            var now = Instant.now();
            application.status(after, now);
            application = applications.store(application);
            if (after == ApplicationStatus.INTERVIEW) {
                interviewEvents.recordSelection(application.getId(), now);
            } else if (notifications != null && application.getApplicant() != null
                    && application.getApplicant().getCandidateUserId() != null
                    && Set.of(ApplicationStatus.REVIEWING, ApplicationStatus.APPROVED, ApplicationStatus.HIRED, ApplicationStatus.REJECTED).contains(after)) {
                String jobTitle = application.getJob() != null && application.getJob().getTitle() != null
                        ? application.getJob().getTitle() : "vị trí ứng tuyển";
                String title = switch (after) {
                    case REVIEWING -> "Hồ sơ của bạn cho vị trí " + jobTitle + " đang được doanh nghiệp xem xét";
                    case APPROVED -> "Hồ sơ ứng tuyển vị trí " + jobTitle + " đã được doanh nghiệp phê duyệt";
                    case HIRED -> "Chúc mừng! Bạn đã được tuyển cho vị trí " + jobTitle;
                    case REJECTED -> "Cập nhật kết quả ứng tuyển vị trí " + jobTitle;
                    default -> "Trạng thái hồ sơ ứng tuyển của bạn đã được cập nhật";
                };
                notifications.publishAsyncBestEffort(application.getApplicant().getCandidateUserId(),
                        application.getId(), "ApplicationStatusChanged", title);
            }
        }
        return applicationResponse(application);
    }

    private JobApplication recruiterApplication(UUID id, Actor actor) {
        var application = requireApplication(id);
        org.requireRecruiter(application.getCompanyId(), actor);
        return application;
    }

    private void content(Job job, JobContentRequest request) {
        futureDeadline(request.applicationDeadline());
        validateJson(request.screeningQuestions(), "screeningQuestions", true);
        job.content(request.title().strip(), request.description(), request.requirements(), request.location(),
                request.employmentType(), request.workMode(), request.skills().toArray(String[]::new),
                request.applicationDeadline(), request.reapplyPolicy() == null ? ReapplyPolicy.NEVER : request.reapplyPolicy(),
                mapper.writeValueAsString(request.screeningQuestions()), Instant.now());
    }

    private void verifyCv(ApplyRequest request, UUID owner) {
        if (request.cvFileId() == null) return;
        var cv = cvs.find(owner, request.cvFileId())
                .orElseThrow(() -> new BusinessException(404, "CV không có trong hồ sơ của bạn."));
        if (!cv.cvFileVersion().equals(request.cvFileVersion())
                || !cv.cvFileName().equals(request.cvFileName())
                || !cv.cvMimeType().equals(request.cvMimeType())
                || cv.cvSizeBytes() != request.cvSizeBytes()) {
            throw badRequest("Thông tin CV đã thay đổi. Vui lòng chọn lại CV.");
        }
    }

    private void validateApply(ApplyRequest request) {
        validateJson(request.answers(), "answers", false);
        if (request.cvFileId() == null) {
            if (request.cvFileVersion() != null || request.cvFileName() != null || request.cvMimeType() != null || request.cvSizeBytes() != null) {
                throw badRequest("Thông tin CV cần có cvFileId.");
            }
        } else if (request.cvFileVersion() == null || request.cvFileVersion().isBlank()
                || request.cvFileName() == null || request.cvFileName().isBlank()
                || request.cvMimeType() == null || !Set.of("application/pdf", "application/msword",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document").contains(request.cvMimeType())
                || request.cvSizeBytes() == null || request.cvSizeBytes() <= 0 || request.cvSizeBytes() > 20971520) {
            throw badRequest("Thông tin phiên bản, tên, định dạng hoặc dung lượng CV không hợp lệ.");
        }
    }

    private void validateJson(JsonNode value, String field, boolean array) {
        if (value == null || (array ? !value.isArray() : !value.isArray() && !value.isObject())
                || value.size() > 100 || mapper.writeValueAsString(value).length() > 65536) {
            throw badRequest(field + " phải là " + (array ? "mảng" : "object hoặc mảng") + " JSON tối đa 100 mục và 64 Ki ký tự.");
        }
    }

    private boolean sameSubmission(JobApplication saved, UUID jobId, ApplyRequest request) {
        return saved.getJob().getJobId().equals(jobId) && mapper.readTree(saved.getAnswers()).equals(request.answers())
                && Objects.equals(saved.getCvFileId(), request.cvFileId())
                && Objects.equals(saved.getCvFileVersion(), request.cvFileVersion())
                && Objects.equals(saved.getCvFileName(), request.cvFileName())
                && Objects.equals(saved.getCvMimeType(), request.cvMimeType())
                && Objects.equals(saved.getCvSizeBytes(), request.cvSizeBytes());
    }

    private JobResponse jobResponse(Job job) {
        boolean expired = expired(job);
        return new JobResponse(job.getJobId(), job.getCompanyId(), job.getCreatedByUserId(), job.getTitle(), job.getDescription(),
                job.getRequirements(), job.getLocation(), job.getEmploymentType(), job.getWorkMode(), List.of(job.getSkills()),
                job.getApplicationDeadline(), expired ? JobStatus.CLOSED : job.getStatus(), job.getReapplyPolicy(), mapper.readTree(job.getScreeningQuestions()),
                job.getPublishedAt(), expired ? job.getApplicationDeadline() : job.getClosedAt(), job.getVersion(), job.getCreatedAt(), job.getUpdatedAt());
    }

    private ApplicationResponse applicationResponse(JobApplication application) {
        return new ApplicationResponse(application.getId(), application.getJob().getJobId(), application.getCompanyId(),
                application.getApplicant().getId(), application.getApplicant().getCandidateUserId(), application.getStatus(),
                mapper.readTree(application.getJobSnapshot()), mapper.readTree(application.getAnswers()), application.getCvFileId(),
                application.getCvFileVersion(), application.getCvFileName(), application.getCvMimeType(), application.getCvSizeBytes(),
                application.isShortlisted(), application.getShortlistedByUserId(), application.getShortlistedAt(), application.getSubmittedAt(),
                application.getWithdrawnAt(), application.getWithdrawReason(), application.getVersion(), application.getUpdatedAt());
    }

    private Job requireJob(UUID id) { return jobs.load(id).orElseThrow(() -> missing("công việc")); }
    private JobApplication requireApplication(UUID id) { return applications.load(id).orElseThrow(() -> missing("hồ sơ ứng tuyển")); }
    private static void requireMember(Actor actor) {
        if (!actor.isMember()) throw new BusinessException(403, "Chỉ tài khoản ứng viên được ứng tuyển và quản lý hồ sơ của mình.");
    }
    private static void version(Long current, Long expected) {
        if (expected == null) throw badRequest("Cần gửi version hiện tại.");
        if (!Objects.equals(current, expected)) throw conflict("Dữ liệu đã thay đổi. Hãy tải lại phiên bản mới nhất.");
    }
    private static boolean terminal(ApplicationStatus status) {
        return Set.of(ApplicationStatus.ACCEPTED, ApplicationStatus.HIRED, ApplicationStatus.REJECTED, ApplicationStatus.WITHDRAWN).contains(status);
    }
    private static void validatePage(int page, int size) {
        if (page < 0 || page > 100000 || size < 1 || size > 50) throw badRequest("page phải từ 0 đến 100000 và size từ 1 đến 50.");
    }
    private static BusinessException missing(String name) { return new BusinessException(404, "Không tìm thấy " + name + "."); }
    private static BusinessException conflict(String message) { return new BusinessException(409, message); }
    private static BusinessException badRequest(String message) { return new BusinessException(400, message); }
}
