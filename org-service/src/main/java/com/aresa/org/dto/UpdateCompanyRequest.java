package com.aresa.org.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record UpdateCompanyRequest(
        @NotNull @PositiveOrZero Long version,
        @Valid @NotNull CompanyProfileRequest profile) {}
