package com.aresa.rec.adapter.in.web.dto;

import jakarta.validation.constraints.*;
import java.time.Instant;

public record JobDeadlineRequest(@NotNull @Future Instant applicationDeadline,
        @NotNull @PositiveOrZero Long version) {
    public com.aresa.rec.application.dto.JobDeadlineRequest toInput() {
        return new com.aresa.rec.application.dto.JobDeadlineRequest(
            applicationDeadline, version);
    }
}
