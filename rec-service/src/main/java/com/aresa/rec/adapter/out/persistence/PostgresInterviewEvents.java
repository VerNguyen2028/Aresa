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
    private static final String ROSTER = """
            WITH roster AS (
                SELECT a.id, a.submitted_at, latest.id IS NOT NULL AS invited, latest.delivered_at,
                       COALESCE(
                           NULLIF(regexp_replace(a.answers #>> '{applicationDetails,fullName}', '^\\s+|\\s+$', '', 'g'), ''),
                           NULLIF(regexp_replace(a.answers ->> 'Họ và tên', '^\\s+|\\s+$', '', 'g'), ''),
                           NULLIF(regexp_replace(a.answers ->> 'Họ tên', '^\\s+|\\s+$', '', 'g'), '')
                       ) AS name
                FROM job_application a
                LEFT JOIN LATERAL (
                    SELECT e.id, e.delivered_at FROM interview_event e
                    WHERE e.application_id = a.id AND e.kind = 'INVITATION_SENT'
                    ORDER BY e.created_at DESC, e.id DESC LIMIT 1
                ) latest ON true
                WHERE a.job_id = ? AND a.status = 'INTERVIEW'
            )
            """;
    private final JdbcTemplate jdbc;
    private final JsonMapper mapper;

    public PostgresInterviewEvents(JdbcTemplate jdbc, JsonMapper mapper) {
        this.jdbc = jdbc;
        this.mapper = mapper;
    }

    @Override
    public void recordApplicationUpdate(UUID applicationId, UUID senderId, ApplicationUpdate update, Instant now) {
        jdbc.update("""
                INSERT INTO interview_event (id, application_id, kind, dedupe_key, sender_user_id, created_at)
                VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT (application_id, kind, dedupe_key) DO NOTHING
                """, UUID.randomUUID(), applicationId, update.name(), applicationId, senderId, Timestamp.from(now));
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
    public void recordRejection(UUID applicationId, UUID recruiterId, String reason, Instant now) {
        jdbc.update("""
                INSERT INTO interview_event (id, application_id, kind, dedupe_key, sender_user_id, created_at, rejection_reason)
                VALUES (?, ?, 'APPLICATION_REJECTED', ?, ?, ?, ?)
                ON CONFLICT (application_id, kind, dedupe_key) DO NOTHING
                """, UUID.randomUUID(), applicationId, applicationId, recruiterId, Timestamp.from(now), reason);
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
    public void lockJob(UUID jobId) {
        jdbc.queryForObject("SELECT job_id FROM job WHERE job_id = ? FOR UPDATE", UUID.class, jobId);
    }

    @Override
    public List<UUID> lockInterviewApplications(UUID jobId) {
        return jdbc.queryForList("""
                SELECT id FROM job_application WHERE job_id = ? AND status = 'INTERVIEW' ORDER BY id FOR UPDATE
                """, UUID.class, jobId);
    }

    @Override
    public int countBatch(UUID jobId, UUID key) {
        return jdbc.queryForObject("""
                SELECT count(*) FROM interview_event e JOIN job_application a ON a.id = e.application_id
                WHERE a.job_id = ? AND e.kind = 'INVITATION_SENT' AND e.dedupe_key = ? AND e.content IS NULL
                """, Integer.class, jobId, key);
    }

    @Override
    public InterviewCounts interviewCounts(UUID jobId) {
        return jdbc.queryForObject(ROSTER + """
                SELECT count(*) AS total, count(*) FILTER (WHERE NOT invited AND name IS NOT NULL) AS ready,
                       count(*) FILTER (WHERE NOT invited AND name IS NULL) AS missing_name,
                       count(*) FILTER (WHERE invited AND delivered_at IS NULL) AS queued,
                       count(delivered_at) AS delivered
                FROM roster
                """, (row, index) -> new InterviewCounts(row.getLong("total"), row.getLong("ready"),
                row.getLong("missing_name"), row.getLong("queued"), row.getLong("delivered")), jobId);
    }

    @Override
    public List<InterviewRecipient> interviewRecipients(UUID jobId, int size, long offset) {
        return jdbc.query(ROSTER + "SELECT * FROM roster ORDER BY submitted_at DESC, id DESC LIMIT ? OFFSET ?",
                (row, index) -> recipient(row), jobId, size, offset);
    }

    @Override
    public List<InterviewRecipient> uninvitedRecipients(UUID jobId) {
        return jdbc.query(ROSTER + "SELECT * FROM roster WHERE NOT invited AND name IS NOT NULL ORDER BY id",
                (row, index) -> recipient(row), jobId);
    }

    @Override
    public void queueInvitations(UUID key, UUID senderId, Instant now, List<UUID> applicationIds,
                                 List<InterviewInvitation> invitations) {
        jdbc.batchUpdate("""
                INSERT INTO interview_event (id, application_id, kind, dedupe_key, sender_user_id, created_at, invitation)
                VALUES (?, ?, 'INVITATION_SENT', ?, ?, ?, CAST(? AS jsonb))
                """, java.util.stream.IntStream.range(0, applicationIds.size()).mapToObj(index -> new Object[]{
                UUID.randomUUID(), applicationIds.get(index), key, senderId, Timestamp.from(now),
                mapper.writeValueAsString(invitations.get(index))
        }).toList());
    }

    private InterviewRecipient recipient(ResultSet row) throws SQLException {
        var delivered = row.getTimestamp("delivered_at");
        return new InterviewRecipient(row.getObject("id", UUID.class), row.getString("name"),
                delivered == null ? null : delivered.toInstant(), row.getBoolean("invited"));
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
        return jdbc.query("SELECT e.invitation -> 'attachment' ->> 'name' AS filename, e.content" + FOR_CANDIDATE + " AND e.content IS NOT NULL",
                (row, index) -> new Letter(row.getString("filename"), row.getBytes("content")), candidateId, eventId)
                .stream().findFirst();
    }

    @Override
    public List<Event> pending(int limit, Instant now) {
        return jdbc.query("""
                SELECT e.id, e.application_id, e.kind, e.rejection_reason,
                       CASE WHEN e.kind IN ('APPLICATION_SUBMITTED', 'APPLICATION_WITHDRAWN')
                            THEN j.created_by_user_id
                            ELSE candidate.candidate_user_id END AS recipient_id,
                       a.job_snapshot ->> 'title' AS job_title, a.job_snapshot ->> 'companyName' AS company_name
                FROM interview_event e
                JOIN job_application a ON a.id = e.application_id
                JOIN applicants candidate ON candidate.id = a.applicant_id
                JOIN job j ON j.job_id = a.job_id
                WHERE e.delivered_at IS NULL AND e.retry_at <= ?
                ORDER BY e.retry_at, e.created_at, e.id
                LIMIT ?
                """, (row, index) -> {
                    UUID id = row.getObject("id", UUID.class);
                    String kind = row.getString("kind");
                    String title = switch (kind) {
                        case "INVITATION_SENT" -> "Thư mời phỏng vấn";
                        case "APPLICATION_REJECTED" -> "Hồ sơ đã được từ chối";
                        case "APPLICATION_SUBMITTED" -> "Có hồ sơ ứng tuyển mới";
                        case "APPLICATION_REVIEWING" -> "Hồ sơ của bạn đang được xem xét";
                        case "APPLICATION_HIRED" -> "Bạn đã được tuyển";
                        case "APPLICATION_WITHDRAWN" -> "Ứng viên đã rút hồ sơ ứng tuyển";
                        default -> "Hồ sơ đã chuyển sang vòng phỏng vấn";
                    };
                    String type = switch (kind) {
                        case "INVITATION_SENT" -> "InterviewInvitationSent";
                        case "APPLICATION_REJECTED" -> "ApplicationRejected";
                        case "APPLICATION_SUBMITTED" -> "ApplicationSubmitted";
                        case "APPLICATION_REVIEWING" -> "ApplicationReviewing";
                        case "APPLICATION_HIRED" -> "ApplicationHired";
                        case "APPLICATION_WITHDRAWN" -> "ApplicationWithdrawn";
                        default -> "InterviewSelected";
                    };
                    String jobTitle = row.getString("job_title");
                    String company = row.getString("company_name");
                    if (jobTitle != null && !jobTitle.isBlank()) title += " · " + jobTitle;
                    if (company != null && !company.isBlank()) title += " tại " + company;
                    if (title.length() > 500) {
                    int end = Character.isHighSurrogate(title.charAt(498)) ? 498 : 499;
                    title = title.substring(0, end) + "…";
                }
                return new Event(id, row.getObject("recipient_id", UUID.class),
                            "INVITATION_SENT".equals(kind) ? id : row.getObject("application_id", UUID.class),
                            type, title, row.getString("rejection_reason"));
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
