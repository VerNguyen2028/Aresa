package com.aresa.iam_service.repository;

import com.aresa.iam_service.entity.Account;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class AccountRepository {
    private static final String COLUMNS = "id, issuer, subject, email, email_verified, status, security_version, email_version, "
            + "onboarding_complete, policy_version, display_name, local_credential";

    private static final RowMapper<Account> ROW = (r, n) -> new Account(
            r.getString("id"),
            r.getString("issuer"),
            r.getString("subject"),
            r.getString("email"),
            r.getBoolean("email_verified"),
            r.getString("status"),
            r.getLong("security_version"),
            r.getLong("email_version"),
            r.getBoolean("onboarding_complete"),
            r.getString("policy_version"),
            r.getString("display_name"),
            r.getBoolean("local_credential"));

    private final JdbcTemplate jdbc;

    public AccountRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Account> findByIdentity(String issuer, String subject) {
        return jdbc.query("SELECT " + COLUMNS + " FROM iam.account WHERE issuer = ? AND subject = ?", ROW, issuer, subject)
                .stream().findFirst();
    }

    public Optional<Account> findById(String id) {
        return jdbc.query("SELECT " + COLUMNS + " FROM iam.account WHERE id = ?", ROW, id).stream().findFirst();
    }

    /**
     * Inserts a new account for the (issuer, subject) identity unless one already exists.
     * The unique constraint makes concurrent callbacks for the same identity converge on a single row.
     *
     * @return true if this call created the account
     */
    public boolean insertIfAbsent(String id, String issuer, String subject, String email, boolean emailVerified, String displayName) {
        return jdbc.update("""
                INSERT INTO iam.account (id, issuer, subject, email, email_verified, display_name, status)
                VALUES (?, ?, ?, ?, ?, ?, 'ACTIVE')
                ON CONFLICT ON CONSTRAINT uq_account_identity DO NOTHING
                """, id, issuer, subject, email, emailVerified, displayName) == 1;
    }

    /**
     * Synchronises profile attributes asserted by the verified Keycloak ID token. Never touches roles/status.
     */
    public void updateProfile(String id, String email, boolean emailVerified, String displayName) {
        jdbc.update("""
                UPDATE iam.account
                   SET email_version = email_version + CASE WHEN email IS DISTINCT FROM ? THEN 1 ELSE 0 END,
                       email = ?, email_verified = ?, display_name = ?, updated_at = now()
                 WHERE id = ?
                   AND (email IS DISTINCT FROM ? OR email_verified <> ? OR display_name IS DISTINCT FROM ?)
                """, email, email, emailVerified, displayName, id, email, emailVerified, displayName);
    }

    public void registerGoogle(String accountId, String alias) {
        jdbc.update("""
                INSERT INTO iam.google_registration (account_id, provider_alias)
                VALUES (?, ?) ON CONFLICT DO NOTHING
                """, accountId, alias);
    }

    public boolean hasGoogleRegistration(String accountId, String alias) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM iam.google_registration WHERE account_id = ? AND provider_alias = ?
                )
                """, Boolean.class, accountId, alias));
    }

    public void grantRole(String accountId, String role) {
        jdbc.update("INSERT INTO iam.account_role (account_id, role) VALUES (?, ?) ON CONFLICT DO NOTHING", accountId, role);
    }

    public List<String> roles(String accountId) {
        return jdbc.queryForList("SELECT role FROM iam.account_role WHERE account_id = ? ORDER BY role", String.class, accountId);
    }
}