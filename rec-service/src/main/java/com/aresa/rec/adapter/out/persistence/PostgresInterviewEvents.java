package com.aresa.rec.adapter.out.persistence;

import com.aresa.rec.application.dto.InterviewInvitation;
import com.aresa.rec.application.port.out.InterviewEvents;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

@Repository
public class PostgresInterviewEvents implements InterviewEvents {
    private static final String FOR_CANDIDATE = """
              FROM interview_event e
              JOIN job_application a ON a.id = e.application_id
              JOIN applicants candidate ON candidate.id = a.applicant_id
              WHERE candidate.candidate_user_id = ? AND e.id = ? AND e.kind = 'INVITATION_SENT'
            """;
    private final JdbcTemplate jdbc;
    private final JsonMapper mapper;

    public PostgresInterviewEvents(JdbcTemplate jdbc, JsonMapper mapper) {
        this.jdbc = jdbc;
        this.mapper = mapper;
    }

    @Override
    public void recordSelection(UUID applicationId, UUID recruiterId, Instant now) {
        jdbc.update("""
                INSERT INTO interview_event (id, application_id, kind, dedupe_key, sender_user_id, created_at)
                VALUES (?, ?, 'INTERVIEW_SELECTED', ?, ?, ?)
                ON CONFLICT (application_id, kind, dedupe_key) DO NOTHING
                """, UUID.randomUUID(), applicationId, applicationId, recruiterId, Timestamp.from(now));
    }

    @Override
    public Optional<UUID> recruiterForInterview(UUID applicationId) {
        return jdbc.query("""
                SELECT sender_user_id FROM interview_event
                WHERE application_id = ? AND sender_user_id IS NOT NULL
                    AND kind IN ('INTERVIEW_SELECTED', 'INVITATION_SENT')
                ORDER BY (kind = 'INTERVIEW_SELECTED') DESC, created_at DESC, id DESC LIMIT 1
                """, (row, index) -> row.getObject("sender_user_id", UUID.class), applicationId).stream().findFirst();
    }

    @Override
    public Optional<SentInvitation> latestInvitation(UUID applicationId) {
        return jdbc.query("""
                SELECT created_at, invitation FROM interview_event
                WHERE application_id = ? AND kind = 'INVITATION_SENT'
                ORDER BY created_at DESC, id DESC LIMIT 1
                """, (row, index) -> metadata(row), applicationId).stream().findFirst();
    }

    @Override
    public Optional<StoredInvitation> findSent(UUID applicationId, UUID key) {
        return jdbc.query("""
                SELECT created_at, invitation, content FROM interview_event
                WHERE application_id = ? AND kind = 'INVITATION_SENT' AND dedupe_key = ?
                """, (row, index) -> new StoredInvitation(metadata(row), row.getBytes("content")),
                applicationId, key).stream().findFirst();
    }

    @Override
    public SentInvitation sendInvitation(UUID applicationId, UUID key, UUID senderId, InterviewInvitation invitation,
                                         byte[] bytes, Instant now) {
        return jdbc.queryForObject("""
                INSERT INTO interview_event (id, application_id, kind, dedupe_key, sender_user_id,
                                             created_at, invitation, content)
                VALUES (?, ?, 'INVITATION_SENT', ?, ?, ?, CAST(? AS jsonb), ?)
                RETURNING created_at
                """, (row, index) -> new SentInvitation(row.getTimestamp("created_at").toInstant(), invitation),
                UUID.randomUUID(), applicationId, key, senderId, Timestamp.from(now),
                mapper.writeValueAsString(invitation), bytes);
    }

    @Override
    public Optional<CandidateInvitation> candidateInvitation(UUID candidateId, UUID eventId) {
        return jdbc.query("""
                SELECT e.application_id, e.created_at, e.invitation,
                       a.job_snapshot ->> 'title' AS job_title, a.job_snapshot ->> 'companyName' AS company_name
                """ + FOR_CANDIDATE, (row, index) -> new CandidateInvitation(row.getObject("application_id", UUID.class),
                row.getString("job_title"), row.getString("company_name"), metadata(row)), candidateId, eventId)
                .stream().findFirst();
    }

    @Override
    public Optional<Letter> candidateLetter(UUID candidateId, UUID eventId) {
        return jdbc.query("SELECT e.invitation -> 'attachment' ->> 'name' AS filename, e.content" + FOR_CANDIDATE,
                (row, index) -> new Letter(row.getString("filename"), row.getBytes("content")), candidateId, eventId)
                .stream().findFirst();
    }

    @Override
    public List<Event> pending(int limit, Instant now) {
        return jdbc.query("""
                SELECT e.id, e.application_id, e.kind, candidate.candidate_user_id,
                       a.job_snapshot ->> 'title' AS job_title, a.job_snapshot ->> 'companyName' AS company_name
                FROM interview_event e
                JOIN job_application a ON a.id = e.application_id
                JOIN applicants candidate ON candidate.id = a.applicant_id
                WHERE e.delivered_at IS NULL AND e.retry_at <= ?
                ORDER BY e.retry_at, e.created_at, e.id
                LIMIT ?
                """, (row, index) -> {
                    UUID id = row.getObject("id", UUID.class);
                    boolean invitation = "INVITATION_SENT".equals(row.getString("kind"));
                    String title = invitation ? "Thư mời phỏng vấn" : "Hồ sơ đã chuyển sang vòng phỏng vấn";
                    String jobTitle = row.getString("job_title");
                    String company = row.getString("company_name");
                    if (jobTitle != null && !jobTitle.isBlank()) title += " · " + jobTitle;
                    if (company != null && !company.isBlank()) title += " tại " + company;
                    return new Event(id, row.getObject("candidate_user_id", UUID.class),
                            invitation ? id : row.getObject("application_id", UUID.class),
                            invitation ? "InterviewInvitationSent" : "InterviewSelected", title);
                }, Timestamp.from(now), limit);
    }

    @Override
    public void delivered(UUID eventId, Instant now) {
        jdbc.update("UPDATE interview_event SET delivered_at = ? WHERE id = ? AND delivered_at IS NULL",
                Timestamp.from(now), eventId);
    }

    @Override
    public void defer(UUID eventId, Instant retryAt) {
        jdbc.update("UPDATE interview_event SET retry_at = ? WHERE id = ? AND delivered_at IS NULL",
                Timestamp.from(retryAt), eventId);
    }

    private SentInvitation metadata(ResultSet row) throws SQLException {
        return new SentInvitation(row.getTimestamp("created_at").toInstant(),
                mapper.readValue(row.getString("invitation"), InterviewInvitation.class));
    }
}
