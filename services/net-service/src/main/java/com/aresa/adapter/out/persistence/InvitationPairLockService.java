package com.aresa.adapter.out.persistence;

import com.aresa.application.exception.BadRequestException;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;

/** CT-NET §9: insert-if-absent THEN SELECT FOR UPDATE, always pair -> invitation. */
@Service
@RequiredArgsConstructor
public class InvitationPairLockService implements com.aresa.application.port.out.InvitationPairLockPort {
    private final JdbcTemplate jdbc;

    public static String low(String a, String b) { return a.compareTo(b) <= 0 ? a : b; }
    public static String high(String a, String b) { return a.compareTo(b) <= 0 ? b : a; }

    @Transactional(propagation = Propagation.MANDATORY)
    public void lock(String a, String b) {
        if (a == null || b == null || a.isBlank() || b.isBlank() || a.equals(b)) {
            throw new BadRequestException("Canonical pair cần hai userId khác nhau");
        }
        String low = low(a,b), high = high(a,b);
        jdbc.update("""
            INSERT INTO connection_pairs(id, low_user_id, high_user_id, version, updated_at)
            VALUES (?, ?, ?, 1, now()) ON CONFLICT(low_user_id, high_user_id) DO NOTHING
            """, java.util.UUID.randomUUID().toString(), low, high);
        jdbc.query("""
            SELECT id FROM connection_pairs
            WHERE low_user_id=? AND high_user_id=? FOR UPDATE
            """, rs -> { while (rs.next()) { /* wait for PostgreSQL row lock */ } return null; }, low, high);
    }

    /** Serialize concurrent follow/unfollow retries for a COMPANY target as well.
     *  USER follows use the canonical pair row; company targets have no user pair.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void lockCompanyFollow(String followerId, String companyId) {
        if (followerId == null || followerId.isBlank()
                || companyId == null || companyId.isBlank()) {
            throw new BadRequestException("Follow key không hợp lệ");
        }
        String key = "company-follow:" + followerId.length() + ":" + followerId
                + ":" + companyId;
        jdbc.query("SELECT pg_advisory_xact_lock(hashtextextended(?, 0))",
                rs -> { while (rs.next()) { /* transaction-scoped advisory lock */ }
                    return null; }, key);
    }

    /** Caller MUST own row lock in current transaction. */
    @Transactional(propagation = Propagation.MANDATORY)
    public long bumpVersion(String a, String b) {
        return jdbc.queryForObject("""
            UPDATE connection_pairs SET version=version+1, updated_at=now()
            WHERE low_user_id=? AND high_user_id=? RETURNING version
            """, Long.class, low(a,b), high(a,b));
    }
    public long currentVersion(String a, String b) {
        List<Long> versions=jdbc.query(
            "SELECT version FROM connection_pairs WHERE low_user_id=? AND high_user_id=?",
            (rs,n)->rs.getLong(1), low(a,b), high(a,b));
        // Baseline for no pair record: no connection, no block and no follow.
        return versions.isEmpty() ? 1L : versions.get(0);
    }
}
