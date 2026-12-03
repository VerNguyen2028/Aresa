package com.aresa.org.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record DeactivateCompanyRequest(
        @NotNull @PositiveOrZero Long version,
        @NotBlank @Size(max = 2000) String reason) {
    public com.aresa.org.application.dto.DeactivateCompanyRequest toInput() {
        return new com.aresa.org.application.dto.DeactivateCompanyRequest(
            version, reason);
    }
}
