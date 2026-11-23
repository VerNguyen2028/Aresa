package com.aresa.adapter.out.persistence.repository;

import com.aresa.application.port.out.HiddenSuggestionStore;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.adapter.out.persistence.entity.HiddenConnectionSuggestion;

public interface HiddenConnectionSuggestionRepository
        extends JpaRepository<HiddenConnectionSuggestion, String>, HiddenSuggestionStore {

    List<HiddenConnectionSuggestion> findByUserId(String userId);
}
