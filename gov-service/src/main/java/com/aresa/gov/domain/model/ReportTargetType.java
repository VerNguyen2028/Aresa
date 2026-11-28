package com.aresa.gov.domain.model;

import java.util.Locale;

import com.aresa.gov.domain.exception.ValidationException;

public enum ReportTargetType {
    POST,
    COMPANY;

    public static ReportTargetType parse(String raw) {
        try {
            return valueOf(raw.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new ValidationException("targetType không hợp lệ, chỉ nhận POST hoặc COMPANY");
        }
    }
}
