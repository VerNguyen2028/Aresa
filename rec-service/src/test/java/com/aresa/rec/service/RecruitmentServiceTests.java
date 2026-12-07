package com.aresa.rec.service;

import com.aresa.rec.application.RecruitmentService;
import com.aresa.rec.application.port.out.*;
import com.aresa.rec.application.dto.*;
import com.aresa.rec.domain.model.*;
import com.aresa.rec.exception.BusinessException;
import com.aresa.rec.domain.model.*;
import com.aresa.rec.security.Actor;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.BeanUtils;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RecruitmentServiceTests {
    private final Jobs jobs = mock(Jobs.class);
    private final Applicants applicants = mock(Applicants.class);
    private final JobApplications applications = mock(JobApplications.class);
    private final RecruitmentAccess org = mock(RecruitmentAccess.class);
    private final InterviewEvents interviewEvents = mock(InterviewEvents.class);
    private final JsonMapper mapper = JsonMapper.builder().build();
    private final RecruitmentService service = new RecruitmentService(jobs, applicants, applications, org, mapper,
            mock(com.aresa.rec.application.port.out.CandidateCvStore.class), interviewEvents);
    private final UUID companyId = UUID.randomUUID();
    private final Actor candidate = new Actor(UUID.randomUUID(), Set.of("member"), "candidate-token");
    private final Actor recruiter = new Actor(UUID.randomUUID(), Set.of("company"), "company-token");
    private Applicant applicant;
    private Job job;

    @Test
    void enteringInterviewQueuesExactlyOneEvent() {
        var application = application();
        when(applications.load(application.getId())).thenReturn(Optional.of(application));
        when(applications.store(application)).thenReturn(application);
        var request = new ApplicationStatusRequest(application.getVersion(), ApplicationStatus.INTERVIEW);

        assertEquals(ApplicationStatus.INTERVIEW, service.applicationStatus(application.getId(), request, recruiter).status());
        assertEquals(ApplicationStatus.INTERVIEW, service.applicationStatus(application.getId(), request, recruiter).status());

        verify(interviewEvents).recordSelection(eq(application.getId()), any());
    }

    @BeforeEach
    void fixture() {
        applicant = BeanUtils.instantiateClass(Applicant.class);
        ReflectionTestUtils.setField(applicant, "id", UUID.randomUUID());
        ReflectionTestUtils.setField(applicant, "candidateUserId", candidate.userId());
        job = Job.draft(companyId, recruiter.userId(), Instant.now());
        job.content("Java Developer", "Phát triển API", null, "Đà Nẵng", "Full-time", "Hybrid",
                new String[]{"Java", "Spring Boot"}, Instant.now().plusSeconds(3600), ReapplyPolicy.NEVER, "[]", Instant.now());
        ReflectionTestUtils.setField(job, "version", 2L);
    }

    @Test
    void publicListOnlyQueriesPublishedJobsAndRejectsOversizedPages() {
        when(jobs.findPublished(any(), eq(0), eq(10))).thenReturn(new PageResponse<>(List.of(), 0, 0, 10, 0));
        assertEquals(0, service.publishedJobs(0, 10).total());
        assertEquals(400, assertThrows(BusinessException.class, () -> service.publishedJobs(0, 51)).status());
        assertEquals(400, assertThrows(BusinessException.class, () -> service.publishedJobs(Integer.MAX_VALUE, 50)).status());
        verifyNoInteractions(org);
    }

    @Test
    void publicDetailReturnsNotFoundWhenPublicQueryHasNoResult() {
        when(jobs.findPublicDetail(job.getJobId())).thenReturn(Optional.empty());
        assertEquals(404, assertThrows(BusinessException.class, () -> service.publishedJob(job.getJobId())).status());
        verify(jobs, never()).load(job.getJobId());
    }

    @Test
    void orgRejectionPreventsCreatingJobs() {
        when(org.requireRecruiter(companyId, recruiter)).thenThrow(new BusinessException(403, "not owner"));
        assertEquals(403, assertThrows(BusinessException.class, () -> service.createJob(companyId, content(2L), recruiter)).status());
        verifyNoInteractions(jobs);
    }

    @Test
    void exportingApplicationsRequiresRecruitingAccessToTheJobsCompany() {
        when(jobs.load(job.getJobId())).thenReturn(Optional.of(job));
        when(org.requireRecruiter(companyId, candidate)).thenThrow(new BusinessException(403, "not owner"));

        assertEquals(403, assertThrows(BusinessException.class,
                () -> service.exportJobApplications(job.getJobId(), candidate, false)).status());
        verifyNoInteractions(applications);
    }

    @Test
    void staleVersionAndPublishedContentCannotBeOverwritten() {
        when(jobs.load(job.getJobId())).thenReturn(Optional.of(job));
        assertEquals(409, assertThrows(BusinessException.class, () -> service.updateDraft(job.getJobId(), content(1L), recruiter)).status());
        job.publish(Instant.now());
        assertEquals(409, assertThrows(BusinessException.class, () -> service.updateDraft(job.getJobId(), content(2L), recruiter)).status());
        verify(jobs, never()).store(any());
    }

    @Test
    void publicationRequiresAValidDeadline() {
        when(jobs.load(job.getJobId())).thenReturn(Optional.of(job));
        ReflectionTestUtils.setField(job, "applicationDeadline", Instant.now().minusSeconds(3600));
        assertEquals(400, assertThrows(BusinessException.class, () -> service.publish(job.getJobId(), new VersionRequest(2L), recruiter)).status());
        assertEquals(JobStatus.DRAFT, job.getStatus());
    }

    @Test
    void recruiterCannotUseCandidateApplyEndpoint() {
        assertEquals(403, assertThrows(BusinessException.class, () -> service.apply(job.getJobId(), "key-1", apply(), recruiter)).status());
        verifyNoInteractions(applicants, applications, jobs, org);
    }

    @Test
    void malformedKeyAndIncompleteCvAreRejectedBeforeDatabaseAccess() {
        assertEquals(400, assertThrows(BusinessException.class, () -> service.apply(job.getJobId(), "key with whitespace", apply(), candidate)).status());
        var cv = new ApplyRequest(mapper.createObjectNode(), UUID.randomUUID(), null, null, null, null);
        assertEquals(400, assertThrows(BusinessException.class, () -> service.apply(job.getJobId(), "key-1", cv, candidate)).status());
        verifyNoInteractions(applicants, applications, jobs, org);
    }

    @Test
    void closedJobsAndExpiredJobsRejectNewApplications() {
        readyForNewApplication();
        job.close(Instant.now());
        assertEquals(409, assertThrows(BusinessException.class, () -> service.apply(job.getJobId(), "key-1", apply(), candidate)).status());
        job.publish(Instant.now());
        ReflectionTestUtils.setField(job, "applicationDeadline", Instant.now().minusSeconds(3600));
        assertEquals(409, assertThrows(BusinessException.class, () -> service.apply(job.getJobId(), "key-2", apply(), candidate)).status());
        verifyNoInteractions(org);
        verify(applications, never()).store(any());
    }

    @Test
    void orgOutageFailsClosedBeforeSavingApplication() {
        readyForNewApplication();
        job.publish(Instant.now());
        when(org.requirePublicRecruiting(companyId)).thenThrow(new BusinessException(503, "offline"));
        assertEquals(503, assertThrows(BusinessException.class, () -> service.apply(job.getJobId(), "key-1", apply(), candidate)).status());
        verify(applications, never()).store(any());
    }

    @Test
    void newApplicationUsesServerIdentityAndSnapshotWhileHoldingApplicantLock() {
        readyForNewApplication();
        job.publish(Instant.now());
        when(org.requirePublicRecruiting(companyId)).thenReturn(new RecruitmentAccess.CompanyAccess(companyId, "Aresa", true, true));
        when(applications.store(any())).thenAnswer(invocation -> {
            var application = invocation.getArgument(0, JobApplication.class);
            ReflectionTestUtils.setField(application, "version", 0L);
            return application;
        });

        var result = service.apply(job.getJobId(), "key-1", apply(), candidate);

        assertEquals(candidate.userId(), result.candidateUserId());
        assertEquals(companyId, result.companyId());
        assertEquals(job.getJobId(), result.jobId());
        assertEquals(ApplicationStatus.SUBMITTED, result.status());
        assertEquals("Aresa", result.jobSnapshot().get("companyName").asText());
        assertEquals("Java Developer", result.jobSnapshot().get("title").asText());
        var calls = inOrder(applicants, jobs, applications);
        calls.verify(applicants).ensureApplicant(any(), eq(candidate.userId()));
        calls.verify(applicants).lockByCandidateUserId(candidate.userId());
        calls.verify(applications).findByApplicant_IdAndIdempotencyKey(applicant.getId(), "key-1");
        calls.verify(jobs).findForApplication(job.getJobId());
    }

    @Test
    void exactIdempotentRetryReturnsExistingApplicationEvenAfterClosingJob() {
        var previous = application();
        job.close(Instant.now());
        when(applicants.lockByCandidateUserId(candidate.userId())).thenReturn(Optional.of(applicant));
        when(applications.findByApplicant_IdAndIdempotencyKey(applicant.getId(), "key-1")).thenReturn(Optional.of(previous));

        assertEquals(previous.getId(), service.apply(job.getJobId(), "key-1", apply(), candidate).id());

        verifyNoInteractions(jobs, org);
        verify(applications, never()).store(any());
    }

    @Test
    void idempotencyKeyCannotBeReusedForDifferentAnswersOrJob() {
        var previous = application();
        when(applicants.lockByCandidateUserId(candidate.userId())).thenReturn(Optional.of(applicant));
        when(applications.findByApplicant_IdAndIdempotencyKey(applicant.getId(), "key-1")).thenReturn(Optional.of(previous));
        var different = new ApplyRequest(mapper.createObjectNode().put("answer", "changed"), null, null, null, null, null);
        assertEquals(409, assertThrows(BusinessException.class, () -> service.apply(job.getJobId(), "key-1", different, candidate)).status());
        assertEquals(409, assertThrows(BusinessException.class, () -> service.apply(UUID.randomUUID(), "key-1", apply(), candidate)).status());
        verifyNoInteractions(jobs, org);
    }

    @Test
    void existingApplicationPreventsApplyingTwiceWithDifferentKeys() {
        readyForNewApplication();
        job.publish(Instant.now());
        when(applications.existsByApplicant_CandidateUserIdAndJob_JobId(applicant.getCandidateUserId(), job.getJobId())).thenReturn(true);
        assertEquals(409, assertThrows(BusinessException.class, () -> service.apply(job.getJobId(), "new-key", apply(), candidate)).status());
        verify(applications, never()).store(any());
    }

    @Test
    void candidateCannotReadOrWithdrawAnotherCandidatesApplication() {
        var application = application();
        var other = new Actor(UUID.randomUUID(), Set.of("member"), "other-token");
        when(applications.load(application.getId())).thenReturn(Optional.of(application));
        when(applicants.lockByCandidateUserId(other.userId())).thenReturn(Optional.of(applicant));
        when(org.requireRecruiter(companyId, other)).thenThrow(new BusinessException(403, "candidate"));
        assertEquals(403, assertThrows(BusinessException.class, () -> service.application(application.getId(), other)).status());
        assertEquals(403, assertThrows(BusinessException.class, () -> service.withdraw(application.getId(), new WithdrawRequest(0L, null), other)).status());
        verify(applications, never()).store(any());
    }

    @Test
    void candidateCanWithdrawOwnApplicationButNotReopenFinalDecision() {
        var application = application();
        when(applications.load(application.getId())).thenReturn(Optional.of(application));
        when(applicants.lockByCandidateUserId(candidate.userId())).thenReturn(Optional.of(applicant));
        when(applications.store(application)).thenReturn(application);
        assertEquals(ApplicationStatus.WITHDRAWN, service.withdraw(application.getId(), new WithdrawRequest(0L, "Lý do cá nhân"), candidate).status());
        assertEquals("Lý do cá nhân", application.getWithdrawReason());
        application.status(ApplicationStatus.HIRED, Instant.now());
        assertEquals(409, assertThrows(BusinessException.class, () -> service.withdraw(application.getId(), new WithdrawRequest(0L, null), candidate)).status());
    }

    @Test
    void recruiterTransitionsCannotUndoFinalDecisionsOrImpersonateWithdrawal() {
        var application = application();
        when(applications.load(application.getId())).thenReturn(Optional.of(application));
        when(applications.store(application)).thenReturn(application);
        assertEquals(409, assertThrows(BusinessException.class,
                () -> service.applicationStatus(application.getId(), new ApplicationStatusRequest(0L, ApplicationStatus.WITHDRAWN), recruiter)).status());
        assertEquals(ApplicationStatus.REVIEWING, service.applicationStatus(application.getId(), new ApplicationStatusRequest(0L, ApplicationStatus.REVIEWING), recruiter).status());
        assertEquals(ApplicationStatus.HIRED, service.applicationStatus(application.getId(), new ApplicationStatusRequest(0L, ApplicationStatus.HIRED), recruiter).status());
        assertEquals(409, assertThrows(BusinessException.class,
                () -> service.applicationStatus(application.getId(), new ApplicationStatusRequest(0L, ApplicationStatus.REVIEWING), recruiter)).status());
    }

    @Test
    void expiredJobReadsAsClosedBeforeTheSchedulerRuns() {
        job.publish(Instant.now().minusSeconds(7200));
        var deadline = Instant.now().minusSeconds(1);
        ReflectionTestUtils.setField(job, "applicationDeadline", deadline);
        when(jobs.findPublicDetail(job.getJobId())).thenReturn(Optional.of(job));
        var response = service.publishedJob(job.getJobId());
        assertEquals(JobStatus.CLOSED, response.status());
        assertEquals(deadline, response.closedAt());
        service.closeExpiredJobs();
        verify(jobs).closeExpired(any(Instant.class));
    }

    @Test
    void missingOrPastDeadlineCannotBeSavedOrPublished() {
        when(jobs.load(job.getJobId())).thenReturn(Optional.of(job));
        var missing = new JobContentRequest("Java", "API", null, null, null, null,
                List.of(), null, ReapplyPolicy.NEVER, mapper.createArrayNode(), null);
        assertEquals(400, assertThrows(BusinessException.class,
                () -> service.createJob(companyId, missing, recruiter)).status());
        ReflectionTestUtils.setField(job, "applicationDeadline", null);
        assertEquals(400, assertThrows(BusinessException.class,
                () -> service.publish(job.getJobId(), new VersionRequest(2L), recruiter)).status());
        ReflectionTestUtils.setField(job, "applicationDeadline", Instant.now().minusSeconds(1));
        assertEquals(400, assertThrows(BusinessException.class,
                () -> service.publish(job.getJobId(), new VersionRequest(2L), recruiter)).status());
        verify(jobs, never()).store(any());
    }

    @Test
    void renewalReopensTheSameJobAndKeepsItsPublishedDate() {
        job.publish(Instant.now().minusSeconds(7200));
        var published = job.getPublishedAt();
        ReflectionTestUtils.setField(job, "applicationDeadline", Instant.now().minusSeconds(1));
        when(jobs.load(job.getJobId())).thenReturn(Optional.of(job));
        when(jobs.store(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var deadline = Instant.now().plusSeconds(7200);
        var result = service.renew(job.getJobId(), new JobDeadlineRequest(deadline, 2L), recruiter);
        assertEquals(job.getJobId(), result.jobId());
        assertEquals(published, result.publishedAt());
        assertEquals(deadline, result.applicationDeadline());
        assertEquals(JobStatus.PUBLISHED, result.status());
        assertNull(result.closedAt());
        verifyNoInteractions(applications);
    }

    @Test
    void repostCreatesANewRoundWithoutMovingOldApplications() {
        job.publish(Instant.now().minusSeconds(7200));
        ReflectionTestUtils.setField(job, "applicationDeadline", Instant.now().minusSeconds(1));
        when(jobs.load(job.getJobId())).thenReturn(Optional.of(job));
        when(jobs.store(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var result = service.repost(job.getJobId(), new JobDeadlineRequest(Instant.now().plusSeconds(7200), 2L), recruiter);
        assertNotEquals(job.getJobId(), result.jobId());
        assertEquals(job.getCompanyId(), result.companyId());
        assertEquals(job.getTitle(), result.title());
        assertEquals(List.of(job.getSkills()), result.skills());
        assertEquals(JobStatus.PUBLISHED, result.status());
        assertEquals(JobStatus.CLOSED, job.getStatus());
        verifyNoInteractions(applications);
    }

    @Test
    void renewalExtendsAnActiveJobWithoutChangingItsPostedDate() {
        job.publish(Instant.now().minusSeconds(120));
        var published = job.getPublishedAt();
        var deadline = job.getApplicationDeadline().plusSeconds(3600);
        when(jobs.load(job.getJobId())).thenReturn(Optional.of(job));
        when(jobs.store(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.renew(job.getJobId(), new JobDeadlineRequest(deadline, 2L), recruiter);

        assertEquals(job.getJobId(), result.jobId());
        assertEquals(published, result.publishedAt());
        assertEquals(deadline, result.applicationDeadline());
        assertEquals(JobStatus.PUBLISHED, result.status());
        verifyNoInteractions(applications);
    }

    @Test
    void renewalRejectsDraftsAndRepostStillRequiresClosure() {
        when(jobs.load(job.getJobId())).thenReturn(Optional.of(job));
        var future = new JobDeadlineRequest(Instant.now().plusSeconds(7200), 2L);
        assertEquals(409, assertThrows(BusinessException.class,
                () -> service.renew(job.getJobId(), future, recruiter)).status());
        job.publish(Instant.now());
        assertEquals(409, assertThrows(BusinessException.class,
                () -> service.repost(job.getJobId(), future, recruiter)).status());
        job.close(Instant.now());
        assertEquals(409, assertThrows(BusinessException.class,
                () -> service.renew(job.getJobId(), new JobDeadlineRequest(future.applicationDeadline(), 1L), recruiter)).status());
        assertEquals(400, assertThrows(BusinessException.class,
                () -> service.renew(job.getJobId(), new JobDeadlineRequest(job.getApplicationDeadline(), 2L), recruiter)).status());
        assertEquals(400, assertThrows(BusinessException.class,
                () -> service.repost(job.getJobId(), new JobDeadlineRequest(Instant.now().minusSeconds(1), 2L), recruiter)).status());
        verify(jobs, never()).store(any());
    }

    @Test
    void deletionRetainsApplicationsAndCannotBeReopenedOrReadPublicly() {
        job.publish(Instant.now());
        when(jobs.load(job.getJobId())).thenReturn(Optional.of(job));
        service.deleteJob(job.getJobId(), new VersionRequest(2L), recruiter);
        assertEquals(JobStatus.DELETED, job.getStatus());
        assertNotNull(job.getClosedAt());
        verify(jobs).store(job);
        verifyNoInteractions(applications);
        assertEquals(404, assertThrows(BusinessException.class,
                () -> service.publishedJob(job.getJobId())).status());
        assertEquals(404, assertThrows(BusinessException.class,
                () -> service.close(job.getJobId(), new VersionRequest(2L), recruiter)).status());
    }

    @Test
    void lifecycleOperationsCheckOwnershipBeforeSaving() {
        job.close(Instant.now());
        when(jobs.load(job.getJobId())).thenReturn(Optional.of(job));
        doThrow(new BusinessException(403, "not owner")).when(org).requireRecruiter(companyId, candidate);
        var request = new JobDeadlineRequest(Instant.now().plusSeconds(7200), 2L);
        assertEquals(403, assertThrows(BusinessException.class, () -> service.renew(job.getJobId(), request, candidate)).status());
        assertEquals(403, assertThrows(BusinessException.class, () -> service.repost(job.getJobId(), request, candidate)).status());
        assertEquals(403, assertThrows(BusinessException.class, () -> service.deleteJob(job.getJobId(), new VersionRequest(2L), candidate)).status());
        verify(jobs, never()).store(any());
    }

    @Test
    void recruiterApprovesAndCandidateAcceptsTransitionsToAcceptedWithDecisionMetadata() {
        var app = application();
        when(applications.load(app.getId())).thenReturn(Optional.of(app));
        when(applicants.lockByCandidateUserId(candidate.userId())).thenReturn(Optional.of(applicant));
        when(applications.store(app)).thenReturn(app);

        assertEquals(409, assertThrows(BusinessException.class,
                () -> service.respondApproval(app.getId(), new CandidateDecisionRequest(0L, true, null), candidate)).status());

        var approved = service.applicationStatus(app.getId(), new ApplicationStatusRequest(0L, ApplicationStatus.APPROVED), recruiter);
        assertEquals(ApplicationStatus.APPROVED, approved.status());

        var other = new Actor(UUID.randomUUID(), Set.of("member"), "other-token");
        when(applicants.lockByCandidateUserId(other.userId())).thenReturn(Optional.of(applicant));
        assertEquals(403, assertThrows(BusinessException.class,
                () -> service.respondApproval(app.getId(), new CandidateDecisionRequest(0L, true, null), other)).status());

        var accepted = service.respondApproval(app.getId(), new CandidateDecisionRequest(0L, true, "Sẵn sàng nhận việc"), candidate);
        assertEquals(ApplicationStatus.ACCEPTED, accepted.status());
        assertTrue(accepted.answers().get("candidateDecision").get("accepted").asBoolean());
        assertNotNull(accepted.answers().get("candidateDecision").get("decidedAt"));
        assertEquals(409, assertThrows(BusinessException.class,
                () -> service.withdraw(app.getId(), new WithdrawRequest(0L, null), candidate)).status());
    }

    @Test
    void candidateDecliningApprovalTransitionsToWithdrawn() {
        var app = application();
        when(applications.load(app.getId())).thenReturn(Optional.of(app));
        when(applicants.lockByCandidateUserId(candidate.userId())).thenReturn(Optional.of(applicant));
        when(applications.store(app)).thenReturn(app);

        service.applicationStatus(app.getId(), new ApplicationStatusRequest(0L, ApplicationStatus.APPROVED), recruiter);
        var declined = service.respondApproval(app.getId(), new CandidateDecisionRequest(0L, false, "Đã nhận offer khác"), candidate);
        assertEquals(ApplicationStatus.WITHDRAWN, declined.status());
        assertFalse(declined.answers().get("candidateDecision").get("accepted").asBoolean());
        assertEquals("Đã nhận offer khác", app.getWithdrawReason());
    }

    private JobContentRequest content(Long version) {
        return new JobContentRequest("Java Developer", "Phát triển API", null, "Đà Nẵng", "Full-time", "Hybrid",
                List.of("Java"), Instant.now().plusSeconds(3600), ReapplyPolicy.NEVER, mapper.createArrayNode(), version);
    }

    private ApplyRequest apply() { return new ApplyRequest(mapper.createObjectNode(), null, null, null, null, null); }

    private JobApplication application() {
        var application = JobApplication.submit(job, applicant, "key-1", "{}", "{}", null, null, null, null, null, Instant.now());
        ReflectionTestUtils.setField(application, "version", 0L);
        return application;
    }

    private void readyForNewApplication() {
        when(applicants.lockByCandidateUserId(candidate.userId())).thenReturn(Optional.of(applicant));
        when(applications.findByApplicant_IdAndIdempotencyKey(eq(applicant.getId()), anyString())).thenReturn(Optional.empty());
        when(jobs.findForApplication(job.getJobId())).thenReturn(Optional.of(job));
        when(org.requirePublicRecruiting(companyId)).thenReturn(new RecruitmentAccess.CompanyAccess(companyId, "Aresa", true, true));
    }
}
