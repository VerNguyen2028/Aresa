package com.aresa.rec.service;

import com.aresa.rec.adapter.out.org.OrgClient;
import com.aresa.rec.application.port.in.RecruitmentUseCases;
import com.aresa.rec.application.port.out.InterviewEvents;
import com.aresa.rec.application.dto.*;
import com.aresa.rec.domain.model.Job;
import com.aresa.rec.exception.BusinessException;
import com.aresa.rec.domain.model.*;
import com.aresa.rec.adapter.out.persistence.*;
import com.aresa.rec.security.Actor;
import java.sql.DriverManager;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.scheduling.annotation.ScheduledAnnotationBeanPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {"spring.jpa.hibernate.ddl-auto=create", "app.not.delivery-enabled=false"})
@EnabledIfEnvironmentVariable(named = "REC_POSTGRES_TESTS", matches = "1")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DirtiesContext
class JobLifecyclePostgresTests {
    private static final String schema = "rec_expiry_test_" + UUID.randomUUID().toString().replace("-", "");
    private static final String url = System.getenv().getOrDefault("DB_URL", "jdbc:postgresql://"
            + System.getenv().getOrDefault("DB_HOST", "localhost") + ":"
            + System.getenv().getOrDefault("DB_PORT", "5432") + "/"
            + System.getenv().getOrDefault("DB_NAME", "aresa_rec"));
    @Autowired RecruitmentUseCases service;
    @Autowired com.aresa.rec.application.port.out.Jobs jobs;
    @Autowired JobApplicationRepository applications;
    @Autowired ConfigurableApplicationContext context;
    @MockitoBean OrgClient org;
    @MockitoBean InterviewEvents interviewEvents;

    @DynamicPropertySource
    static void isolatedSchema(DynamicPropertyRegistry properties) throws Exception {
        try (var connection = DriverManager.getConnection(url, System.getenv("DB_USERNAME"), System.getenv("DB_PASSWORD"));
                var statement = connection.createStatement()) {
            statement.execute("CREATE SCHEMA " + schema);
        }
        properties.add("spring.datasource.url", () -> url);
        properties.add("spring.datasource.hikari.schema", () -> schema);
        properties.add("spring.jpa.properties.hibernate.default_schema", () -> schema);
    }

    @AfterAll
    void cleanup() throws Exception {
        context.getBean(ScheduledAnnotationBeanPostProcessor.class).destroy();
        if (!schema.matches("rec_expiry_test_[a-f0-9]{32}")) throw new IllegalStateException("Invalid test schema");
        try (var connection = DriverManager.getConnection(url, System.getenv("DB_USERNAME"), System.getenv("DB_PASSWORD"));
                var statement = connection.createStatement()) {
            statement.execute("DROP SCHEMA " + schema + " CASCADE");
        }
    }

    @Test
    void closedJobExportFiltersHiredRowsAndStaysWithinTheJob() {
        var mapper = JsonMapper.builder().build();
        var company = UUID.randomUUID();
        var recruiter = new Actor(UUID.randomUUID(), Set.of("company"), "test");
        when(org.requirePublicRecruiting(company)).thenReturn(new OrgClient.CompanyAccess(company, "Aresa", true, true));
        var content = new JobContentRequest("AI Engineer", "Phát triển AI", "Python", "Đà Nẵng", "Full-time", "Hybrid",
                List.of("Python"), Instant.now().plusSeconds(3600), ReapplyPolicy.NEVER, mapper.createArrayNode(), null);
        var draft = service.createJob(company, content, recruiter);
        var job = service.publish(draft.jobId(), new VersionRequest(draft.version()), recruiter);
        var otherDraft = service.createJob(company, content, recruiter);
        var otherJob = service.publish(otherDraft.jobId(), new VersionRequest(otherDraft.version()), recruiter);
        var input = new ApplyRequest(mapper.createObjectNode().put("Họ tên", "Đồng Vinh"), null, null, null, null, null);
        var candidate = new Actor(UUID.randomUUID(), Set.of("member"), "test");
        var hired = service.apply(job.jobId(), "hired", input, candidate);
        var reviewing = service.applicationStatus(hired.id(),
                new ApplicationStatusRequest(hired.version(), ApplicationStatus.REVIEWING), recruiter);
        service.applicationStatus(hired.id(), new ApplicationStatusRequest(reviewing.version(), ApplicationStatus.HIRED), recruiter);
        var submitted = service.apply(job.jobId(), "submitted", input,
                new Actor(UUID.randomUUID(), Set.of("member"), "test"));
        service.apply(otherJob.jobId(), "other", input, candidate);
        service.close(otherJob.jobId(), new VersionRequest(otherJob.version()), recruiter);
        service.close(job.jobId(), new VersionRequest(job.version()), recruiter);

        var all = service.exportJobApplications(job.jobId(), recruiter, false);
        assertEquals(2, all.size());
        assertEquals(Set.of(hired.id(), submitted.id()),
                new HashSet<>(all.stream().map(ApplicationExportRow::id).toList()));
        var approved = service.exportJobApplications(job.jobId(), recruiter, true);
        assertEquals(List.of(hired.id()), approved.stream().map(ApplicationExportRow::id).toList());
        assertEquals("Đồng Vinh", mapper.readTree(approved.getFirst().answers()).path("Họ tên").asText());
    }

    @Test
    void expiryAndRecruitmentRoundsPersistWithoutDestroyingApplicationHistory() {
        var mapper = JsonMapper.builder().build();
        var company = UUID.randomUUID();
        var recruiter = new Actor(UUID.randomUUID(), Set.of("company"), "test");
        var candidate = new Actor(UUID.randomUUID(), Set.of("member"), "test");
        when(org.requirePublicRecruiting(company)).thenReturn(new OrgClient.CompanyAccess(company, "Aresa", true, true));
        var now = Instant.now();
        var request = new JobContentRequest("Java Developer", "Phát triển API", "Java", "Đà Nẵng", "Full-time", "Hybrid",
                List.of("Java"), now.plusSeconds(3600), ReapplyPolicy.NEVER, mapper.createArrayNode(), null);
        var draft = service.createJob(company, request, recruiter);
        assertEquals(404, assertThrows(BusinessException.class, () -> service.publishedJob(draft.jobId())).status());
        var published = service.publish(draft.jobId(), new VersionRequest(draft.version()), recruiter);
        assertEquals(JobStatus.PUBLISHED, service.publishedJob(published.jobId()).status());
        var application = service.apply(published.jobId(), "postgres-lifecycle", new ApplyRequest(mapper.createObjectNode(), null, null, null, null, null), candidate);
        var interview = service.applicationStatus(application.id(),
                new ApplicationStatusRequest(application.version(), ApplicationStatus.INTERVIEW), recruiter);
        verify(interviewEvents).recordSelection(eq(application.id()), eq(recruiter.userId()), any());
        var paused = service.pause(published.jobId(), new VersionRequest(published.version()), recruiter);
        assertEquals(JobStatus.PAUSED, paused.status());
        assertEquals(0, service.publishedJobs(0, 10).total());
        assertEquals(paused.jobId(), service.companyJobs(company, recruiter, JobListing.ACTIVE, 0, 10).items().getFirst().jobId());
        assertEquals(0, service.companyJobs(company, recruiter, JobListing.HISTORY, 0, 10).total());
        assertEquals(409, assertThrows(BusinessException.class, () -> service.apply(published.jobId(), "paused",
                new ApplyRequest(mapper.createObjectNode(), null, null, null, null, null),
                new Actor(UUID.randomUUID(), Set.of("member"), "test"))).status());
        var edited = service.updateDraft(paused.jobId(), new JobContentRequest("Java Developer II", "Mô tả mới",
                request.requirements(), request.location(), request.employmentType(), request.workMode(), request.skills(),
                request.applicationDeadline(), request.reapplyPolicy(), request.screeningQuestions(), paused.version()), recruiter);
        assertEquals(JobStatus.PAUSED, edited.status());
        assertEquals("Java Developer II", edited.title());
        var extended = service.renew(edited.jobId(),
                new JobDeadlineRequest(now.plusSeconds(5400), edited.version()), recruiter);
        assertEquals(JobStatus.PAUSED, extended.status());
        var resumed = service.reopen(extended.jobId(), new JobDeadlineRequest(null, extended.version()), recruiter);
        assertEquals(JobStatus.PUBLISHED, resumed.status());
        service.pause(resumed.jobId(), new VersionRequest(resumed.version()), recruiter);
        var expired = jobs.load(published.jobId()).orElseThrow();
        expired.content(expired.getTitle(), expired.getDescription(), expired.getRequirements(), expired.getLocation(),
                expired.getEmploymentType(), expired.getWorkMode(), expired.getSkills(), now.minusSeconds(1),
                expired.getReapplyPolicy(), expired.getScreeningQuestions(), now);
        expired = jobs.store(expired);
        var beforeSweep = expired.getVersion();
        assertEquals(JobStatus.CLOSED, service.companyJobs(company, recruiter, 0, 10).items().getFirst().status());
        assertEquals(0, service.companyJobs(company, recruiter, JobListing.ACTIVE, 0, 10).total());
        assertEquals(expired.getJobId(), service.companyJobs(company, recruiter, JobListing.HISTORY, 0, 10).items().getFirst().jobId());
        assertEquals(0, service.publishedJobs(0, 10).total());
        assertThrows(BusinessException.class, () -> service.apply(published.jobId(), "expired", new ApplyRequest(mapper.createObjectNode(), null, null, null, null, null),
                new Actor(UUID.randomUUID(), Set.of("member"), "test")));
        service.closeExpiredJobs();
        var closed = jobs.load(published.jobId()).orElseThrow();
        assertEquals(JobStatus.CLOSED, closed.getStatus());
        assertEquals(JobStatus.CLOSED, service.publishedJob(published.jobId()).status());
        assertEquals(beforeSweep + 1, closed.getVersion());
        assertEquals(closed.getApplicationDeadline(), closed.getClosedAt());
        assertThrows(BusinessException.class, () -> service.renew(published.jobId(), new JobDeadlineRequest(now.plusSeconds(7200), beforeSweep), recruiter));
        var renewed = service.reopen(closed.getJobId(), new JobDeadlineRequest(now.plusSeconds(7200), closed.getVersion()), recruiter);
        assertEquals(closed.getPublishedAt(), renewed.publishedAt());
        assertEquals(published.jobId(), renewed.jobId());
        assertEquals(1, service.jobApplications(renewed.jobId(), recruiter, 0, 10).total());
        assertEquals(0, service.companyJobs(company, recruiter, JobListing.HISTORY, 0, 10).total());
        var manuallyClosed = service.close(renewed.jobId(), new VersionRequest(renewed.version()), recruiter);
        var reposted = service.repost(manuallyClosed.jobId(), new JobDeadlineRequest(now.plusSeconds(10800), manuallyClosed.version()), recruiter);
        assertNotEquals(published.jobId(), reposted.jobId());
        assertEquals(new ApplicationCheck(true, false), service.checkApplication(published.jobId(), candidate));
        assertEquals(new ApplicationCheck(true, true), service.checkApplication(reposted.jobId(), candidate));
        var another = new Actor(UUID.randomUUID(), Set.of("member"), "test");
        assertFalse(service.checkApplication(reposted.jobId(), another).alreadyApplied());
        assertEquals(409, assertThrows(BusinessException.class, () -> service.apply(reposted.jobId(), "duplicate-round",
                new ApplyRequest(mapper.createObjectNode(), null, null, null, null, null), candidate)).status());
        service.withdraw(application.id(), new WithdrawRequest(interview.version(), "Đổi đợt tuyển"), candidate);
        assertFalse(service.checkApplication(reposted.jobId(), candidate).alreadyApplied());
        assertTrue(service.checkApplication(published.jobId(), candidate).alreadyApplied(), "Original policy is NEVER");
        assertEquals(0, service.jobApplications(reposted.jobId(), recruiter, 0, 10).total());
        assertEquals(1, service.jobApplications(manuallyClosed.jobId(), recruiter, 0, 10).total());
        var history = service.companyJobs(company, recruiter, JobListing.HISTORY, 0, 10).items().getFirst();
        assertEquals(manuallyClosed.jobId(), history.jobId());
        assertEquals(409, assertThrows(BusinessException.class,
                () -> service.repost(history.jobId(), new JobDeadlineRequest(now.plusSeconds(10800), manuallyClosed.version()), recruiter)).status());
        service.deleteJob(history.jobId(), new VersionRequest(history.version()), recruiter);
        assertEquals(JobStatus.DELETED, service.companyJobs(company, recruiter, JobListing.HISTORY, 0, 10).items().getFirst().status());
        assertEquals(JobStatus.DELETED, jobs.load(published.jobId()).orElseThrow().getStatus());
        assertEquals(1, service.companyJobs(company, recruiter, 0, 10).total());
        assertEquals(1, service.publishedJobs(0, 10).total());
        assertEquals(application.id(), applications.findById(application.id()).orElseThrow().getId());
        assertEquals(published.jobId(), service.application(application.id(), candidate).jobId());
        assertThrows(BusinessException.class, () -> service.publishedJob(published.jobId()));
    }
}
