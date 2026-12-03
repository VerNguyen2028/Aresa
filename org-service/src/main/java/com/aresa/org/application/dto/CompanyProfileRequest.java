package com.aresa.org.application.dto;

import com.aresa.org.domain.model.CompanyProfile;
import java.util.UUID;

public record CompanyProfileRequest(
        String slug,
        String name,
        String description,
        String industry,
        String location,
        UUID logoFileId,
        UUID coverFileId,
        String contactEmail,
        String contactPhone,
        String website,
        Boolean followEnabled,
        Boolean messagingEnabled) {
    public CompanyProfile toProfile() {
        return new CompanyProfile(slug, name.strip(), description, industry, location, logoFileId,
                coverFileId, contactEmail, contactPhone, website, followEnabled, messagingEnabled);
    }
}
