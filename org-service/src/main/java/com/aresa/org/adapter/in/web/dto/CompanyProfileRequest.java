package com.aresa.org.adapter.in.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CompanyProfileRequest(
        @NotBlank @Size(max = 80) @Pattern(regexp = "[a-z0-9]+(?:-[a-z0-9]+)*") String slug,
        @NotBlank @Size(max = 200) String name,
        @Size(max = 10_000) String description,
        @Size(max = 200) String industry,
        @Size(max = 200) String location,
        UUID logoFileId,
        UUID coverFileId,
        @Email @Size(max = 320) String contactEmail,
        @Size(max = 40) String contactPhone,
        @Size(max = 2048) @Pattern(regexp = "https?://[^\\s]+") String website,
        @NotNull Boolean followEnabled,
        @NotNull Boolean messagingEnabled) {
    public com.aresa.org.application.dto.CompanyProfileRequest toInput() {
        return new com.aresa.org.application.dto.CompanyProfileRequest(
            slug, name, description,
            industry, location, logoFileId,
            coverFileId, contactEmail, contactPhone,
            website, followEnabled, messagingEnabled);
    }
}
