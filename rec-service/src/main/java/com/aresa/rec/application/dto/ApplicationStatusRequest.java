package com.aresa.rec.application.dto;

import com.aresa.rec.domain.model.ApplicationStatus;

public record ApplicationStatusRequest(Long version, ApplicationStatus status, String reason) {
    public ApplicationStatusRequest(Long version, ApplicationStatus status) {
        this(version, status, null);
    }
}
