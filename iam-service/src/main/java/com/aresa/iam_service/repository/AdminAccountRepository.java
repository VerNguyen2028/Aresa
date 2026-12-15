package com.aresa.iam_service.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class AdminAccountRepository {
    private static final String MANAGEABLE = """
            a.deleted_at IS NULL
            AND EXISTS (SELECT 1 FROM iam.account_role r WHERE r.account_id = a.id
                        AND r.role IN ('USER', 'MEMBER', 'COMPANY', 'EMPLOYER'))
            AND NOT EXISTS (SELECT 1 FROM iam.account_role r WHERE r.account_id = a.id AND r.role = 'ADMIN')
            """;
    private static final String SELECT = """
            SELECT a.id, a.email, a.display_name, a.status, a.created_at, a.security_version,
                   CASE WHEN EXISTS (SELECT 1 FROM iam.account_role r WHERE r.account_id = a.id
                                     AND r.role IN ('COMPANY', 'EMPLOYER'))
                        THEN 'COMPANY' ELSE 'MEMBER' END AS account_type,
                   (SELECT e.reason FROM iam.security_audit_event e WHERE e.account_id = a.id
                    AND e.reason IS NOT NULL ORDER BY e.event_id DESC LIMIT 1) AS reason
            FROM iam.account a WHERE
            """ + MANAGEABLE;

    public record ManagedAccount(String id, String email, String displayName, String status,
                                 Instant joinedAt, long version, String type, String reason) {}

    private static final RowMapper<ManagedAccount> ROW = (row, n) -> new ManagedAccount(
            row.getString("id"), row.getString("email"), row.getString("display_name"),
            row.getString("status"), row.getTimestamp("created_at").toInstant(),
            row.getLong("security_version"), row.getString("account_type"), row.getString("reason"));

    private final JdbcTemplate jdbc;

    public AdminAccountRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record AccountTotals(long members, long companies, long locked) {}

    public AccountTotals totals() {
        return jdbc.queryForObject("""
                SELECT count(*) FILTER (WHERE account_type = 'MEMBER') AS members,
                       count(*) FILTER (WHERE account_type = 'COMPANY') AS companies,
                       count(*) FILTER (WHERE status = 'LOCKED') AS locked
                FROM (%s) managed
                """.formatted(SELECT), (row, n) -> new AccountTotals(row.getLong("members"),
                        row.getLong("companies"), row.getLong("locked")));
    }

    public List<ManagedAccount> list(String type, String status, String query, int offset, int limit) {
        return jdbc.query("""
                SELECT * FROM (%s) managed
                WHERE account_type = ? AND (? = '' OR status = ?)
                  AND strpos(lower(concat_ws(' ', display_name, email)), lower(?)) > 0
                ORDER BY created_at DESC, id DESC LIMIT ? OFFSET ?
                """.formatted(SELECT), ROW, type, status, status, query, limit, offset);
    }

    public Optional<ManagedAccount> find(String id) {
        return jdbc.query(SELECT + " AND a.id = ?", ROW, id).stream().findFirst();
    }

    public boolean changeStatus(String id, long version, String status, boolean delete) {
        return jdbc.update("""
                UPDATE iam.account a
                SET status = ?, deleted_at = CASE WHEN ? THEN now() ELSE NULL END,
                    security_version = security_version + 1, updated_at = now()
                WHERE a.id = ? AND a.security_version = ? AND
                """ + MANAGEABLE, status, delete, id, version) == 1;
    }

    public void recordDecision(String id, String actorId, String action, String reason) {
        jdbc.update("""
                INSERT INTO iam.security_audit_event (account_id, actor_account_id, event_type, reason, outcome, occurred_at)
                VALUES (?, ?, ?, ?, 'SUCCESS', now())
                """, id, actorId, "ACCOUNT_" + action, reason);
    }
}
