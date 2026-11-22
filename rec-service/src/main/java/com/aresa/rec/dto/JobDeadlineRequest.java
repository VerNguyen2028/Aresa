package com.aresa.rec.dto;

import jakarta.validation.constraints.*;
import java.time.Instant;

public record JobDeadlineRequest(@NotNull @Future Instant applicationDeadline,
        @NotNull @PositiveOrZero Long version) {}
