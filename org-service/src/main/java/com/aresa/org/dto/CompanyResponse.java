package com.aresa.org.dto;

import com.aresa.org.entity.CompanyPageEntity;
import com.aresa.org.model.CompanyStatus;
import java.time.Instant;
import java.util.UUID;

public record CompanyResponse(UUID companyId, String slug, String name, String description,
        String industry, String location, UUID logoFileId, UUID coverFileId, String website,
        boolean followEnabled, boolean messagingEnabled, CompanyStatus status,
        boolean verified, boolean canRecruit, Instant createdAt, Instant updatedAt) {
    public static CompanyResponse from(CompanyPageEntity company) {
        return new CompanyResponse(company.getCompanyId(), company.getSlug(), company.getName(),
                company.getDescription(), company.getIndustry(), company.getLocation(),
                company.getLogoFileId(), company.getCoverFileId(), company.getWebsite(),
                company.isFollowEnabled(), company.isMessagingEnabled(), company.getStatus(),
                company.isVerified(), company.canRecruit(), company.getCreatedAt(), company.getUpdatedAt());
    }
}
