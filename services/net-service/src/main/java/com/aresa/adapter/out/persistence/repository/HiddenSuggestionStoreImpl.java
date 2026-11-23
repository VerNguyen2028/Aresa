package com.aresa.adapter.out.persistence.repository;

import com.aresa.adapter.out.persistence.entity.HiddenConnectionSuggestion;
import com.aresa.application.port.out.HiddenSuggestionStore;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class HiddenSuggestionStoreImpl implements HiddenSuggestionStore {
    private final HiddenConnectionSuggestionRepository repository;
    private final JdbcTemplate jdbc;

    public HiddenSuggestionStoreImpl(HiddenConnectionSuggestionRepository repository, JdbcTemplate jdbc) {
        this.repository = repository;
        this.jdbc = jdbc;
    }

    @Override
    public List<HiddenConnectionSuggestion> findByUserId(String userId) {
        return repository.findByUserId(userId);
    }

    @Override
    public void hideOrUpdate(String userId, String targetUserId, String feedback) {
        jdbc.update("""
            INSERT INTO hidden_connection_suggestions(id, user_id, target_user_id, feedback, created_at)
            VALUES (?, ?, ?, ?, now())
            ON CONFLICT (user_id, target_user_id)
            DO UPDATE SET feedback = COALESCE(EXCLUDED.feedback, hidden_connection_suggestions.feedback)
            """, UUID.randomUUID().toString(), userId, targetUserId, feedback);
    }
}