package com.aresa.application.port.in;

import com.aresa.application.model.RelationshipFact;
import java.util.List;
import java.util.Map;

public interface NetworkQueryUseCase {
    Overview overview(String userId);
    record Overview(long pendingSent, long connections, long following) {}

    long connectionCount(String currentUserId, String targetUserId);
    List<String> mutualConnections(String currentUserId, String targetUserId);
    List<RelationshipFact> relationships(String viewerId, List<String> targetIds);
    Map<String, Object> relationship(String currentUserId, String targetUserId);
}
