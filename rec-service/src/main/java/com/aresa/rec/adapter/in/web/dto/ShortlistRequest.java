package com.aresa.rec.adapter.in.web.dto;

import jakarta.validation.constraints.*;

public record ShortlistRequest(@NotNull @PositiveOrZero Long version, @NotNull Boolean shortlisted) {
    public com.aresa.rec.application.dto.ShortlistRequest toInput() {
        return new com.aresa.rec.application.dto.ShortlistRequest(
            version, shortlisted);
    }
}
