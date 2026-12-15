package com.aresa.rec.adapter.out.persistence;

import com.aresa.rec.application.port.out.CandidateCvStore;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PostgresCandidateCvs implements CandidateCvStore {
    private static final String FIELDS = "file_id, file_name, mime_type, size_bytes, created_at";
    private final JdbcTemplate jdbc;

    public PostgresCandidateCvs(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<FileRef> list(UUID owner) {
        return jdbc.query("SELECT " + FIELDS + " FROM candidate_cv WHERE owner_user_id = ? AND deleted_at IS NULL "
                + "ORDER BY created_at DESC, file_id DESC", PostgresCandidateCvs::reference, owner);
    }

    @Override
    public Optional<FileRef> find(UUID owner, UUID fileId) {
        return jdbc.query("SELECT " + FIELDS + " FROM candidate_cv WHERE owner_user_id = ? AND file_id = ? "
                + "AND deleted_at IS NULL FOR SHARE", PostgresCandidateCvs::reference, owner, fileId).stream().findFirst();
    }

    @Override
    public Optional<Content> content(UUID owner, UUID fileId, boolean includeArchived) {
        return jdbc.query("SELECT " + FIELDS + ", content FROM candidate_cv WHERE owner_user_id = ? AND file_id = ? "
                + (includeArchived ? "" : "AND deleted_at IS NULL"),
                (row, index) -> new Content(reference(row, index), row.getBytes("content")), owner, fileId)
                .stream().findFirst();
    }

    @Override
    public boolean remove(UUID owner, UUID fileId) {
        // Wait for any concurrent application holding the shared CV lock to commit.
        int removed = jdbc.update("""
                UPDATE candidate_cv SET deleted_at = now()
                WHERE owner_user_id = ? AND file_id = ? AND deleted_at IS NULL
                """, owner, fileId);
        if (removed == 0) return false;
        jdbc.update("""
                DELETE FROM candidate_cv c WHERE owner_user_id = ? AND file_id = ?
                  AND NOT EXISTS (SELECT 1 FROM job_application a WHERE a.cv_file_id = c.file_id)
                """, owner, fileId);
        return true;
    }

    @Override
    public FileRef create(UUID owner, String name, String mimeType, byte[] content) {
        return jdbc.queryForObject("""
                INSERT INTO candidate_cv(file_id, owner_user_id, file_name, mime_type, size_bytes, content)
                VALUES (?, ?, ?, ?, ?, ?) RETURNING
                """ + FIELDS, PostgresCandidateCvs::reference, UUID.randomUUID(), owner, name,
                mimeType, content.length, content);
    }

    private static FileRef reference(ResultSet row, int index) throws SQLException {
        return new FileRef(row.getObject("file_id", UUID.class), "v1", row.getString("file_name"),
                row.getString("mime_type"), row.getLong("size_bytes"), row.getTimestamp("created_at").toInstant());
    }
}
