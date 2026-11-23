package com.aresa.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

/** One owner-authorized NET request; max 100 targets to bound DB load. */
public record BatchRelationshipRequest(
        @NotEmpty @Size(max = 100) List<@NotBlank String> targetIds) {}
