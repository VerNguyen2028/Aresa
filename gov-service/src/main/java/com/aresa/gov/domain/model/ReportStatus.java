package com.aresa.gov.domain.model;

import java.util.Locale;

import com.aresa.gov.domain.exception.ValidationException;

public enum ReportStatus {
    PENDING,
    IN_REVIEW,
    RESOLVED,
    DISMISSED;

    public static ReportStatus parse(String raw) {
        try {
            return valueOf(raw.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new ValidationException("status không hợp lệ");
        }
    }
}
