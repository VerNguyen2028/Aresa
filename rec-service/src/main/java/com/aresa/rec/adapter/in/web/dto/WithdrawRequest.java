package com.aresa.rec.adapter.in.web.dto;

import jakarta.validation.constraints.*;

public record WithdrawRequest(@NotNull @PositiveOrZero Long version, @Size(max = 2000) String reason) {
    public com.aresa.rec.application.dto.WithdrawRequest toInput() {
        return new com.aresa.rec.application.dto.WithdrawRequest(
            version, reason);
    }
}
