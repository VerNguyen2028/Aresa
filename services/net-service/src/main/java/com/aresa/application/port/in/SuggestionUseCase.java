package com.aresa.application.port.in;

import com.aresa.adapter.in.web.dto.SuggestionResponse;
import java.util.List;

public interface SuggestionUseCase {
    void hide(String userId, String targetUserId, String feedback);
    List<SuggestionResponse> suggestions(String userId, int limit);
}