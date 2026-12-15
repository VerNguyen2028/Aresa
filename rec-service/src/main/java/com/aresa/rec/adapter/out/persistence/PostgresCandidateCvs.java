package com.aresa.rec.adapter.out.persistence;

import com.aresa.rec.adapter.out.med.MedStorageClient;
import com.aresa.rec.application.port.out.CandidateCvStore;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PostgresCandidateCvs implements CandidateCvStore {
    private static final String FIELDS = "file_id, file_name, mime_type, size_bytes, created_at";
    private final JdbcTemplate jdbc;
    private final MedStorageClient medClient;

    public PostgresCandidateCvs(JdbcTemplate jdbc) {
        this(jdbc, null);
    }

    @Autowired
    public PostgresCandidateCvs(JdbcTemplate jdbc, MedStorageClient medClient) {
        this.jdbc = jdbc;
        this.medClient = medClient;
    }

    @Override
    public List<FileRef> list(UUID owner) {
        return jdbc.query("SELECT " + FIELDS + " FROM candidate_cv WHERE owner_user_id = ? "
                + "ORDER BY created_at DESC, file_id DESC", PostgresCandidateCvs::reference, owner);
    }

    @Override
    public Optional<FileRef> find(UUID owner, UUID fileId) {
        return jdbc.query("SELECT " + FIELDS + " FROM candidate_cv WHERE owner_user_id = ? AND file_id = ?",
                PostgresCandidateCvs::reference, owner, fileId).stream().findFirst();
    }

    @Override
    public Optional<Content> content(UUID owner, UUID fileId) {
        return jdbc.query("SELECT " + FIELDS + ", content, med_file_id FROM candidate_cv WHERE owner_user_id = ? AND file_id = ?",
                (row, index) -> {
                    FileRef ref = reference(row, index);
                    byte[] bytes = row.getBytes("content");
                    UUID medFileId = row.getObject("med_file_id", UUID.class);
                    if ((bytes == null || bytes.length == 0) && medFileId != null && medClient != null) {
                        bytes = medClient.download(medFileId).orElse(null);
                    }
                    return bytes != null ? new Content(ref, bytes) : null;
                }, owner, fileId).stream().filter(java.util.Objects::nonNull).findFirst();
    }

    @Override
    public FileRef create(UUID owner, String name, String mimeType, byte[] content) {
        UUID medFileId = medClient != null ? medClient.uploadCv(owner, name, content).orElse(null) : null;
        UUID fileId = medFileId != null ? medFileId : UUID.randomUUID();
        byte[] inlineBytes = medFileId != null ? null : content;
        return jdbc.queryForObject("""
                INSERT INTO candidate_cv(file_id, owner_user_id, file_name, mime_type, size_bytes, content, med_file_id)
                VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING
                """ + FIELDS, PostgresCandidateCvs::reference, fileId, owner, name,
                mimeType, content.length, inlineBytes, medFileId);
    }

    private static FileRef reference(ResultSet row, int index) throws SQLException {
        return new FileRef(row.getObject("file_id", UUID.class), "v1", row.getString("file_name"),
                row.getString("mime_type"), row.getLong("size_bytes"), row.getTimestamp("created_at").toInstant());
    }
}
