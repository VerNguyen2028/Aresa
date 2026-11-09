package com.aresa.iam_service.entity;

import java.time.Instant;
import java.util.Map;
import java.util.LinkedHashMap;

public record IdentityOperation(
        long id, String accountId, String callerScope, String type, String status,
        String fingerprint, String metadata, Instant createdAt, Instant completedAt, String errorCode) {

    public Map<String, Object> publicView() {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("oprationId", Long.toString(id));
        view.put("operationType", type);
        view.put("status", status);
        view.put("createdAt", createdAt.toString());
        view.put("completedAt", completedAt != null ? completedAt.toString() : null);

        if (errorCode != null) {
            view.put("errorCode", errorCode);
        }
        return view;
    }
}
