package com.aresa.application.port.in;

import com.aresa.adapter.in.web.dto.RelationshipFact;
import java.util.List;
import java.util.Map;

public interface NetworkQueryUseCase {
    long connectionCount(String currentUserId, String targetUserId);
    List<String> mutualConnections(String currentUserId, String targetUserId);
    List<RelationshipFact> relationships(String viewerId, List<String> targetIds);
    Map<String, Object> relationship(String currentUserId, String targetUserId);
}