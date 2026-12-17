package com.aresa.rec.service;

import com.aresa.rec.adapter.out.org.OrgClient;
import com.aresa.rec.application.InterviewService;
import com.aresa.rec.application.dto.InterviewInvitation.Details;
import com.aresa.rec.application.dto.ApplicationStatusRequest;
import com.aresa.rec.application.port.in.RecruitmentUseCases;
import com.aresa.rec.application.port.out.InterviewEvents;
import com.aresa.rec.domain.model.ApplicationStatus;
import com.aresa.rec.exception.BusinessException;
import com.aresa.rec.security.Actor;
import java.sql.DriverManager;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {"app.not.delivery-enabled=false", "spring.jpa.hibernate.ddl-auto=none"})
@EnabledIfEnvironmentVariable(named = "REC_POSTGRES_TESTS", matches = "1")
class BulkInterviewPostgresTests {
    private static final String SCHEMA = "rec_bulk_test_" + UUID.randomUUID().toString().replace("-", "");
    private static final String URL = System.getenv("DB_URL");

    @Autowired JdbcTemplate jdbc;
    @Autowired InterviewService service;
    @Autowired RecruitmentUseCases recruitment;
    @Autowired InterviewEvents events;
    @MockitoBean OrgClient org;

    @DynamicPropertySource
    static void createSchema(DynamicPropertyRegistry registry) throws Exception {
        try (var connection = DriverManager.getConnection(URL, System.getenv("DB_USERNAME"), System.getenv("DB_PASSWORD"));
             var statement = connection.createStatement()) {
            statement.execute("CREATE SCHEMA " + SCHEMA);
            connection.setSchema(SCHEMA);
            ScriptUtils.executeSqlScript(connection, new FileSystemResource("docs/postgresql-schema.sql"));
        }
        registry.add("spring.datasource.url", () -> URL);
        registry.add("spring.datasource.hikari.schema", () -> SCHEMA);
        registry.add("spring.jpa.properties.hibernate.default_schema", () -> SCHEMA);
    }

    @AfterAll
    static void dropSchema() throws Exception {
        try (var connection = DriverManager.getConnection(URL, System.getenv("DB_USERNAME"), System.getenv("DB_PASSWORD"));
             var statement = connection.createStatement()) {
            statement.execute("DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
        }
    }

    @Test
    void queuesSixHundredPersonalizedLettersForOneJobAcrossAllPages() {
        UUID companyId = UUID.randomUUID();
        Actor recruiter = new Actor(UUID.randomUUID(), Set.of("company"), "test");
        UUID job = addJob(companyId, recruiter.userId(), "Vị trí thử nghiệm");
        UUID other = addJob(companyId, recruiter.userId(), "Tin khác");
        addApplications(job, companyId, 1001, 601);
        addApplications(other, companyId, 1, 1);
        jdbc.update("UPDATE job_application SET answers = '{}' WHERE job_id = ? AND idempotency_key = '601'", job);
        var roster = service.roster(job, recruiter, 30, 20);
        assertEquals(601, roster.counts().total());
        assertEquals(600, roster.counts().ready());
        assertEquals(1, roster.counts().missingName());
        assertEquals(31, roster.totalPages());
        assertEquals(1, roster.items().size());

        var details = new Details("Thư mời", Instant.now().plusSeconds(3600), "online", "",
                "https://meet.example.org/interview", "recruiting@example.org", "Hẹn gặp bạn.");
        UUID key = UUID.randomUUID();
        assertThrows(BusinessException.class, () -> service.sendBatch(job, key,
                new InterviewService.BulkRequest(details, 599), recruiter));
        var request = new InterviewService.BulkRequest(details, 600);
        assertEquals(600, service.sendBatch(job, key, request, recruiter).queued());
        assertEquals(600, service.sendBatch(job, key, request, recruiter).queued());
        assertEquals(600, service.roster(job, recruiter, 0, 20).counts().queued());
        assertEquals(0, service.roster(job, recruiter, 0, 20).counts().ready());
        assertEquals(1, service.roster(other, recruiter, 0, 20).counts().ready());
        assertEquals(600, jdbc.queryForObject("""
                SELECT count(*) FROM interview_event e JOIN job_application a ON a.id = e.application_id
                WHERE a.job_id = ? AND e.dedupe_key = ? AND e.kind = 'INVITATION_SENT'
                  AND e.invitation #>> '{details,message}' = 'Chào Ứng viên ' || a.idempotency_key || ',' || chr(10) || chr(10) || 'Hẹn gặp bạn.'
                """, Integer.class, job, key));
        var row = jdbc.queryForMap("""
                SELECT e.id, a.candidate_user_id FROM interview_event e JOIN job_application j ON j.id = e.application_id
                JOIN applicants a ON a.id = j.applicant_id WHERE e.dedupe_key = ? LIMIT 1
                """, key);
        UUID event = (UUID) row.get("id");
        var candidate = new Actor((UUID) row.get("candidate_user_id"), Set.of("member"), "test");
        assertEquals("Thư mời", service.invitation(candidate, event).metadata().invitation().details().subject());
        assertThrows(BusinessException.class, () -> service.letter(candidate, event));
        assertThrows(BusinessException.class, () -> service.invitation(
                new Actor(UUID.randomUUID(), Set.of("member"), "test"), event));
    }

    @Test
    void rejectionRequiresAReasonAndQueuesOneNoticeOnlyForItsCandidate() {
        UUID company = UUID.randomUUID();
        var recruiter = new Actor(UUID.randomUUID(), Set.of("company"), "test");
        UUID job = addJob(company, recruiter.userId(), "Vị trí thử nghiệm");
        addApplications(job, company, 1, 0);
        var application = jdbc.queryForMap("""
                SELECT j.id, a.candidate_user_id FROM job_application j
                JOIN applicants a ON a.id = j.applicant_id WHERE j.job_id = ?
                """, job);
        UUID id = (UUID) application.get("id");
        UUID candidate = (UUID) application.get("candidate_user_id");
        var invalid = new ApplicationStatusRequest(0L, ApplicationStatus.REJECTED, "  ");
        assertEquals(400, assertThrows(BusinessException.class,
                () -> recruitment.applicationStatus(id, invalid, recruiter)).status());
        assertEquals("SUBMITTED", jdbc.queryForObject("SELECT status FROM job_application WHERE id = ?", String.class, id));

        String reason = "Kinh nghiệm chưa phù hợp.\\nCảm ơn bạn đã ứng tuyển.";
        var rejected = recruitment.applicationStatus(id,
                new ApplicationStatusRequest(0L, ApplicationStatus.REJECTED, " " + reason + " "), recruiter);
        assertEquals(ApplicationStatus.REJECTED, rejected.status());
        recruitment.applicationStatus(id,
                new ApplicationStatusRequest(rejected.version(), ApplicationStatus.REJECTED, reason), recruiter);
        var notices = events.pending(1000, Instant.now()).stream().filter(event -> event.resourceId().equals(id)).toList();
        assertEquals(1, notices.size());
        assertEquals(candidate, notices.getFirst().recipientId());
        assertEquals("ApplicationRejected", notices.getFirst().eventType());
        assertEquals(reason, notices.getFirst().reason());
    }

    private UUID addJob(UUID companyId, UUID recruiterId, String title) {
        return jdbc.queryForObject("""
                INSERT INTO job (job_id, company_id, created_by_user_id, title, status, created_at, updated_at)
                VALUES (gen_random_uuid(), ?, ?, ?, 'PUBLISHED', now(), now()) RETURNING job_id
                """, UUID.class, companyId, recruiterId, title);
    }

    private void addApplications(UUID jobId, UUID companyId, int applications, int interviewCount) {
        var applicants = jdbc.queryForList("""
                INSERT INTO applicants (id, candidate_user_id) SELECT gen_random_uuid(), gen_random_uuid()
                FROM generate_series(1, ?) RETURNING id
                """, UUID.class, applications);
        jdbc.batchUpdate("""
                INSERT INTO job_application (id, job_id, company_id, applicant_id, idempotency_key, status,
                                             job_snapshot, answers, submitted_at, updated_at)
                VALUES (gen_random_uuid(), ?, ?, ?, ?, ?, '{}',
                        jsonb_build_object('applicationDetails', jsonb_build_object('fullName', CAST(? AS text))),
                        now(), now())
                """, java.util.stream.IntStream.rangeClosed(1, applications).mapToObj(index -> new Object[]{
                jobId, companyId, applicants.get(index - 1), Integer.toString(index),
                index <= interviewCount ? "INTERVIEW" : "SUBMITTED", "Ứng viên " + index
        }).toList());
    }
}
