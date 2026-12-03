package com.aresa.rec.service;

import com.aresa.rec.adapter.out.org.OrgClient;
import com.aresa.rec.application.port.in.RecruitmentUseCases;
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

@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=create")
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
        var expired = jobs.load(published.jobId()).orElseThrow();
        expired.content(expired.getTitle(), expired.getDescription(), expired.getRequirements(), expired.getLocation(),
                expired.getEmploymentType(), expired.getWorkMode(), expired.getSkills(), now.minusSeconds(1),
                expired.getReapplyPolicy(), expired.getScreeningQuestions(), now);
        expired = jobs.store(expired);
        var beforeSweep = expired.getVersion();
        assertEquals(JobStatus.CLOSED, service.companyJobs(company, recruiter, 0, 10).items().getFirst().status());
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
        var renewed = service.renew(closed.getJobId(), new JobDeadlineRequest(now.plusSeconds(7200), closed.getVersion()), recruiter);
        assertEquals(closed.getPublishedAt(), renewed.publishedAt());
        assertEquals(published.jobId(), renewed.jobId());
        assertEquals(1, service.jobApplications(renewed.jobId(), recruiter, 0, 10).total());
        var manuallyClosed = service.close(renewed.jobId(), new VersionRequest(renewed.version()), recruiter);
        var reposted = service.repost(manuallyClosed.jobId(), new JobDeadlineRequest(now.plusSeconds(10800), manuallyClosed.version()), recruiter);
        assertNotEquals(published.jobId(), reposted.jobId());
        assertEquals(0, service.jobApplications(reposted.jobId(), recruiter, 0, 10).total());
        service.deleteJob(manuallyClosed.jobId(), new VersionRequest(manuallyClosed.version()), recruiter);
        assertEquals(JobStatus.DELETED, jobs.load(published.jobId()).orElseThrow().getStatus());
        assertEquals(1, service.companyJobs(company, recruiter, 0, 10).total());
        assertEquals(1, service.publishedJobs(0, 10).total());
        assertEquals(application.id(), applications.findById(application.id()).orElseThrow().getId());
        assertEquals(published.jobId(), service.application(application.id(), candidate).jobId());
        assertThrows(BusinessException.class, () -> service.publishedJob(published.jobId()));
    }
}
