package com.aresa.rec.application.dto;

import java.time.Instant;

public record JobDeadlineRequest(Instant applicationDeadline,
        Long version) {}
