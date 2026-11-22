package com.aresa.rec.dto;

import jakarta.validation.constraints.*;

public record WithdrawRequest(@NotNull @PositiveOrZero Long version, @Size(max = 2000) String reason) {}
