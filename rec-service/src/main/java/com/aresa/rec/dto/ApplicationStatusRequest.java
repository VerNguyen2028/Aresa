package com.aresa.rec.dto;

import com.aresa.rec.model.ApplicationStatus;
import jakarta.validation.constraints.*;

public record ApplicationStatusRequest(@NotNull @PositiveOrZero Long version, @NotNull ApplicationStatus status) {}
