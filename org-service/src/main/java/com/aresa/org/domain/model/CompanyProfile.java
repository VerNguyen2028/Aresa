package com.aresa.org.domain.model;

import java.util.UUID;

public record CompanyProfile(String slug, String name, String description, String industry,
        String location, UUID logoFileId, UUID coverFileId, String contactEmail,
        String contactPhone, String website, boolean followEnabled, boolean messagingEnabled) {}
