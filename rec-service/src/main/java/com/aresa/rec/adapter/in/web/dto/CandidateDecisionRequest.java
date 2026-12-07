package com.aresa.rec.adapter.in.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CandidateDecisionRequest(
        @NotNull @PositiveOrZero Long version,
        @NotNull Boolean accepted,
        @Size(max = 2000) String reason) {
    public com.aresa.rec.application.dto.CandidateDecisionRequest toInput() {
        return new com.aresa.rec.application.dto.CandidateDecisionRequest(version, accepted, reason);
    }
}
