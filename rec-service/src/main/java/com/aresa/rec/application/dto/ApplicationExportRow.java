package com.aresa.rec.application.dto;

import com.aresa.rec.domain.model.ApplicationStatus;
import java.time.Instant;
import java.util.UUID;

public record ApplicationExportRow(UUID id, String jobTitle, ApplicationStatus status,
        String answers, boolean shortlisted, Instant submittedAt) {}
