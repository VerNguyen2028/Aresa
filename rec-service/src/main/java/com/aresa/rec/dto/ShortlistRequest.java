package com.aresa.rec.dto;

import jakarta.validation.constraints.*;

public record ShortlistRequest(@NotNull @PositiveOrZero Long version, @NotNull Boolean shortlisted) {}
