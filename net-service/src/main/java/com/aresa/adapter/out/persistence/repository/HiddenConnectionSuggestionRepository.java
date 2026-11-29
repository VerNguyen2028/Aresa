package com.aresa.adapter.out.persistence.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.adapter.out.persistence.entity.HiddenConnectionSuggestion;

public interface HiddenConnectionSuggestionRepository
        extends JpaRepository<HiddenConnectionSuggestion, String> {

    List<HiddenConnectionSuggestion> findByUserId(String userId);
}
