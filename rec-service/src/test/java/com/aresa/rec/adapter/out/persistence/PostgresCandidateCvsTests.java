package com.aresa.rec.adapter.out.persistence;

import java.sql.DriverManager;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "REC_POSTGRES_TESTS", matches = "1")
class PostgresCandidateCvsTests {
    @Test
    void onlySubmittedFilesSurviveRemovalAndCanOnlyBeReadAsAttachments() throws Exception {
        try (var connection = DriverManager.getConnection(
                System.getenv().getOrDefault("DB_URL", "jdbc:postgresql://localhost:5432/aresa_rec"),
                System.getenv("DB_USERNAME"), System.getenv("DB_PASSWORD"))) {
            connection.setAutoCommit(false);
            var db = new JdbcTemplate(new SingleConnectionDataSource(connection, true));
            db.execute("SET LOCAL search_path TO pg_temp");
            db.execute("""
                    CREATE TEMP TABLE candidate_cv (
                      file_id uuid PRIMARY KEY, owner_user_id uuid, file_name text,
                      mime_type text, size_bytes int, content bytea, created_at timestamptz DEFAULT now(),
                      deleted_at timestamptz)
                    """);
            db.execute("CREATE TEMP TABLE job_application (cv_file_id uuid)");
            var store = new PostgresCandidateCvs(db);
            var owner = UUID.randomUUID();
            var bytes = new byte[]{1, 2, 3};
            var attached = store.create(owner, "sent.pdf", "application/pdf", bytes).cvFileId();
            var unused = store.create(owner, "unused.pdf", "application/pdf", bytes).cvFileId();
            db.update("INSERT INTO job_application VALUES (?)", attached);
            assertFalse(store.remove(UUID.randomUUID(), attached));
            assertTrue(store.find(owner, attached).isPresent());
            assertTrue(store.remove(owner, attached));
            assertFalse(store.remove(owner, attached));
            assertTrue(store.find(owner, attached).isEmpty());
            assertTrue(store.content(owner, attached, false).isEmpty());
            assertArrayEquals(bytes, store.content(owner, attached, true).orElseThrow().bytes());
            assertEquals(unused, store.list(owner).getFirst().cvFileId());
            assertTrue(store.remove(owner, unused));
            assertTrue(store.content(owner, unused, true).isEmpty());
            assertTrue(store.list(owner).isEmpty());
            connection.rollback();
        }
    }
}
