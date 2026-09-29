package com.aresa.dto;

import com.aresa.entity.ReactionType;

import jakarta.validation.constraints.NotNull;

public record ReactionRequest(

        @NotNull
        ReactionType reactionType
) {
}