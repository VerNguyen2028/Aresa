package com.aresa.dto;

import com.aresa.domain.ReactionType;

import jakarta.validation.constraints.NotNull;

public record ReactionRequest(

        @NotNull
        ReactionType reactionType
) {
}