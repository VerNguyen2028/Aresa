package com.aresa.rec.adapter.in.web.dto;

import jakarta.validation.constraints.*;

public record VersionRequest(@NotNull @PositiveOrZero Long version) {
    public com.aresa.rec.application.dto.VersionRequest toInput() {
        return new com.aresa.rec.application.dto.VersionRequest(
            version);
    }
}
