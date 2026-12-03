package com.aresa.org.adapter.in.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record UpdateCompanyRequest(
        @NotNull @PositiveOrZero Long version,
        @Valid @NotNull CompanyProfileRequest profile) {
    public com.aresa.org.application.dto.UpdateCompanyRequest toInput() {
        return new com.aresa.org.application.dto.UpdateCompanyRequest(
            version, profile.toInput());
    }
}
