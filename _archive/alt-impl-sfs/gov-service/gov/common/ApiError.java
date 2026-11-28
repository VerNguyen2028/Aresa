package com.aresa.gov.common;

import java.util.Map;

public record ApiError(String code, String message, Map<String, String> fieldErrors,
                       boolean retryable, String correlationId) {}
