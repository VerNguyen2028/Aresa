package com.aresa.rec.adapter.in.web.dto;

import com.aresa.rec.domain.model.ApplicationStatus;
import jakarta.validation.constraints.*;

public record ApplicationStatusRequest(@NotNull @PositiveOrZero Long version, @NotNull ApplicationStatus status,
                                       @Size(max = 2000) String reason) {
    public com.aresa.rec.application.dto.ApplicationStatusRequest toInput() {
        return new com.aresa.rec.application.dto.ApplicationStatusRequest(
            version, status, reason);
    }
}
