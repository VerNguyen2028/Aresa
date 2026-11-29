package com.aresa.application.port.out;

import com.aresa.dto.RelationshipResponse;
import java.util.Collection;
import java.util.Map;

public interface RelationshipClient {
    RelationshipResponse getRelationship(String currentUserId, String targetUserId);
    Map<String, RelationshipResponse> getRelationships(String currentUserId, Collection<String> targetUserIds);
}