package com.aresa.application.port.in;

import com.aresa.application.model.SuggestionView;
import java.util.List;

public interface SuggestionUseCase {
    void hide(String userId, String targetUserId, String feedback);
    List<SuggestionView> suggestions(String userId, int limit);
}