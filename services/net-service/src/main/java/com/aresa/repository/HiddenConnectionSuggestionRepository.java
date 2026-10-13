package com.aresa.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.HiddenConnectionSuggestion;

public interface HiddenConnectionSuggestionRepository
        extends JpaRepository<HiddenConnectionSuggestion, String> {

    List<HiddenConnectionSuggestion> findByUserId(String userId);
}
