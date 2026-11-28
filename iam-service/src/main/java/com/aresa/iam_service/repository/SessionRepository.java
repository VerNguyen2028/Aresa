package com.aresa.iam_service.repository;

import com.aresa.iam_service.entity.IamSession;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Application sessions backing the ARESA_AUTH cookie JWT. A JWT is only accepted while its session row is active.
 */
@Repository
public class SessionRepository {

    /** Session joined with the owning account's current state; {@code active} is evaluated with the DB clock. */
    public record SessionState(String sessionId, String accountId, boolean active, boolean revoked,
                               long securityVersion, String accountStatus, long accountSecurityVersion, Instant expiresAt) {}

    private static final RowMapper<IamSession> ROW = (r, n) -> new IamSession(
            r.getString("id"),
            r.getString("account_id"),
            r.getString("provider_session_id"),
            instant(r.getTimestamp("created_at")),
            instant(r.getTimestamp("last_seen_at")),
            instant(r.getTimestamp("expires_at")),
            instant(r.getTimestamp("revoked_at")),
            r.getLong("security_version"),
            r.getString("ip_address"),
            r.getString("browser"));

    private final JdbcTemplate jdbc;

    public SessionRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public IamSession create(String accountId, String providerSessionId, long securityVersion, Duration ttl,
                             String ipAddress, String browser) {
        return jdbc.queryForObject("""
                INSERT INTO iam.session (id, account_id, provider_session_id, expires_at, security_version, ip_address, browser)
                VALUES (?, ?, ?, now() + make_interval(secs => ?), ?, ?, ?)
                RETURNING *
                """, ROW, UUID.randomUUID().toString(), accountId, truncate(providerSessionId, 255), ttl.toSeconds(),
                securityVersion, truncate(ipAddress, 45), truncate(browser, 512));
    }

    public Optional<SessionState> findState(String sessionId) {
        return jdbc.query("""
                SELECT s.id, s.account_id, s.security_version, s.expires_at,
                       s.revoked_at IS NOT NULL AS revoked,
                       (s.revoked_at IS NULL AND s.expires_at > now()) AS active,
                       a.status AS account_status, a.security_version AS account_security_version
                  FROM iam.session s
                  JOIN iam.account a ON a.id = s.account_id
                 WHERE s.id = ?
                """, (r, n) -> new SessionState(
                        r.getString("id"),
                        r.getString("account_id"),
                        r.getBoolean("active"),
                        r.getBoolean("revoked"),
                        r.getLong("security_version"),
                        r.getString("account_status"),
                        r.getLong("account_security_version"),
                        instant(r.getTimestamp("expires_at"))),
                sessionId).stream().findFirst();
    }

    /** Revokes a session owned by the given account. Idempotent. */
    public boolean revoke(String sessionId, String accountId) {
        return jdbc.update("UPDATE iam.session SET revoked_at = now() WHERE id = ? AND account_id = ? AND revoked_at IS NULL",
                sessionId, accountId) == 1;
    }

    public void revokeAll(String accountId) {
        jdbc.update("UPDATE iam.session SET revoked_at = now() WHERE account_id = ? AND revoked_at IS NULL",
                accountId);
    }

    private static Instant instant(Timestamp t) {
        return t == null ? null : t.toInstant();
    }

    private static String truncate(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }
}
