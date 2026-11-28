package com.aresa.iam_service.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Server-side Client -> Keycloak authorization transactions (state, PKCE verifier, nonce, browser binding).
 * All time comparisons use the database clock.
 */
@Repository
public class AuthRepository {
    private final JdbcTemplate db;

    public AuthRepository(JdbcTemplate db) {
        this.db = db;
    }

    public record OidcTransaction(String id, String stateHash, String browserBindingHash, String nonceHash, String codeVerifier,
                                  String redirectUri, String providerAlias, String status, Instant createdAt, Instant expiresAt,
                                  Instant consumedAt, boolean expired) {
        public boolean pending() {
            return "PENDING".equals(status);
        }

        @Override
        public String toString() {
            return "OidcTransaction[id=" + id + ", status=" + status + ", redacted]";
        }
    }

    private static final RowMapper<OidcTransaction> ROW = (r, n) -> new OidcTransaction(
            r.getString("id"),
            r.getString("state_hash"),
            r.getString("browser_binding_hash"),
            r.getString("nonce_hash"),
            r.getString("code_verifier"),
            r.getString("redirect_uri"),
            r.getString("provider_alias"),
            r.getString("status"),
            instant(r.getTimestamp("created_at")),
            instant(r.getTimestamp("expires_at")),
            instant(r.getTimestamp("consumed_at")),
            r.getBoolean("expired"));

    private static final String SELECT = "SELECT *, (expires_at <= now()) AS expired FROM iam.oidc_transaction ";

    public OidcTransaction create(String stateHash, String browserBindingHash, String nonceHash, String codeVerifier,
                                  String redirectUri, String providerAlias, Duration ttl) {
        String id = UUID.randomUUID().toString();
        db.update("""
                INSERT INTO iam.oidc_transaction
                    (id, state_hash, browser_binding_hash, nonce_hash, code_verifier, redirect_uri, provider_alias, expires_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, now() + make_interval(secs => ?))
                """, id, stateHash, browserBindingHash, nonceHash, codeVerifier, redirectUri, providerAlias, ttl.toSeconds());
        return db.queryForObject(SELECT + "WHERE id = ?", ROW, id);
    }

    public Optional<OidcTransaction> findByStateHash(String stateHash) {
        return db.query(SELECT + "WHERE state_hash = ?", ROW, stateHash).stream().findFirst();
    }

    /**
     * Atomically marks a pending, unexpired transaction as consumed. Exactly one concurrent caller can win.
     *
     * @return true if this call consumed the transaction
     */
    public boolean consume(String id) {
        return db.update("""
                UPDATE iam.oidc_transaction SET status = 'CONSUMED', consumed_at = now()
                 WHERE id = ? AND status = 'PENDING' AND expires_at > now()
                """, id) == 1;
    }

    /** Terminates a pending transaction after an error so it can never be completed later. */
    public void markFailed(String id) {
        db.update("UPDATE iam.oidc_transaction SET status = 'FAILED', consumed_at = now() WHERE id = ? AND status = 'PENDING'", id);
    }

    /** Housekeeping: removes transactions that expired more than {@code retention} ago. */
    public int deleteExpired(Duration retention) {
        return db.update("DELETE FROM iam.oidc_transaction WHERE expires_at < now() - make_interval(secs => ?)", retention.toSeconds());
    }

    private static Instant instant(Timestamp t) {
        return t == null ? null : t.toInstant();
    }
}

// Original draft (kept for reference: Refresh/Registration designs are not implemented yet).
//package com.aresa.iam_service.repository;
//
//import org.springframework.context.annotation.Profile;
//
//import org.springframework.stereotype.Repository;
//import org.springframework.jdbc.core.JdbcTemplate;
//import java.time.Instant;
//import java.time.Duration;
//import java.util.UUID;
//
//@Repository
////@Profile("!no-db")
//public class AuthRepository {
//    private final JdbcTemplate db;
//
//    public AuthRepository(JdbcTemplate db) {
//        this.db = db;
//    }
//
//    public record Flow(String id, String cookieHash, String stateHash, String nonce, String challenge, String redirect, String intent,
//                       String accountId, String sessionId, Long targetVersion, String newEmail, Instant created, Instant expires, Instant consumed) {}
//
//    public record Refresh(String id, String sessionId, String csrfHash, long generation, Instant expires, Instant revoked) {}
//
//    public record Registration(String id, String cookieHash, String issuer, String subject, String providerSession, String email, String emailVerified,
//                               String displayName, Instant expires, String accountId, Instant consumed) {}
//
////    public Flow createFlow(String cookie, String state, String nonce, String challenge, String redirect, String intent, String account,
////                           String session, Long target, String newEmail, Duration ttl) {
////        String id = UUID.randomUUID().toString();
////        Instant now = Instant.now();
////        db.update("")
////    }
//
//
//}
