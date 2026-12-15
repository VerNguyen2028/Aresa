package com.aresa.org.adapter.out.persistence;

import com.aresa.org.application.dto.VerificationDocument;
import com.aresa.org.application.port.out.VerificationDocuments;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcVerificationDocuments implements VerificationDocuments {
    private final JdbcTemplate jdbc;

    public JdbcVerificationDocuments(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void store(UUID companyId, VerificationDocument document) {
        jdbc.update("""
                INSERT INTO company_verification_document (company_id, file_id, file_name, content_type, content)
                VALUES (?, ?, ?, ?, ?)
                ON CONFLICT (company_id) DO UPDATE
                    SET file_id = EXCLUDED.file_id, file_name = EXCLUDED.file_name,
                        content_type = EXCLUDED.content_type, content = EXCLUDED.content
                """, companyId, document.id(), document.name(), document.contentType(), document.content());
    }

    @Override
    public boolean exists(UUID companyId, UUID id) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM company_verification_document WHERE company_id = ? AND file_id = ?)
                """, Boolean.class, companyId, id));
    }

    @Override
    public Optional<VerificationDocument> find(UUID companyId, UUID id) {
        return jdbc.query("""
                SELECT file_name, content_type, content FROM company_verification_document
                WHERE company_id = ? AND file_id = ?
                """, (row, index) -> new VerificationDocument(id, row.getString("file_name"),
                        row.getString("content_type"), row.getBytes("content")), companyId, id).stream().findFirst();
    }
}
