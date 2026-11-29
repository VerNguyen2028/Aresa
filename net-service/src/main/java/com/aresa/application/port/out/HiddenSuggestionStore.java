package com.aresa.application.port.out;

import com.aresa.domain.HiddenConnectionSuggestion;
import java.util.List;

public interface HiddenSuggestionStore {
    List<HiddenConnectionSuggestion> findByUserId(String userId);
    void hideOrUpdate(String userId, String targetUserId, String feedback);
}