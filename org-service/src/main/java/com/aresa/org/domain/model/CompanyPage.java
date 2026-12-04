package com.aresa.org.domain.model;

import java.time.Instant;
import java.util.UUID;

public class CompanyPage {
    private UUID accountId;
    private UUID companyId;
    private String slug;
    private String name;
    private String description;
    private String industry;
    private String location;
    private UUID logoFileId;
    private UUID coverFileId;
    private String contactEmail;
    private String contactPhone;
    private String website;
    private boolean followEnabled;
    private boolean messagingEnabled;
    private CompanyStatus status;
    private Instant verifiedAt;
    private Instant deactivatedAt;
    private String deactivationReason;
    private UUID createdByUserId;
    private Long version;
    private Instant createdAt;
    private Instant updatedAt;

    protected CompanyPage() {}

    public CompanyPage(UUID owner, CompanyProfile profile, Instant now) {
        accountId = UUID.randomUUID();
        companyId = UUID.randomUUID();
        createdByUserId = owner;
        status = CompanyStatus.UNVERIFIED;
        createdAt = now;
        updateProfile(profile, now);
    }

    public void updateProfile(CompanyProfile profile, Instant now) {
        var currentProfile = new CompanyProfile(slug, name, description, industry, location, logoFileId, coverFileId,
                contactEmail, contactPhone, website, followEnabled, messagingEnabled);
        if (currentProfile.equals(profile)) return;
        slug = profile.slug();
        name = profile.name();
        description = profile.description();
        industry = profile.industry();
        location = profile.location();
        logoFileId = profile.logoFileId();
        coverFileId = profile.coverFileId();
        contactEmail = profile.contactEmail();
        contactPhone = profile.contactPhone();
        website = profile.website();
        followEnabled = profile.followEnabled();
        messagingEnabled = profile.messagingEnabled();
        if (status == CompanyStatus.VERIFIED) {
            status = CompanyStatus.UNVERIFIED;
            verifiedAt = null;
        }
        updatedAt = now;
    }

    public void markPending(Instant now) {
        status = CompanyStatus.PENDING;
        verifiedAt = null;
        updatedAt = now;
    }

    public void decideVerification(boolean approved, Instant now) {
        status = approved ? CompanyStatus.VERIFIED : CompanyStatus.REJECTED;
        verifiedAt = approved ? now : null;
        updatedAt = now;
    }

    public void deactivate(String reason, Instant now) {
        status = CompanyStatus.DEACTIVATED;
        deactivatedAt = now;
        deactivationReason = reason;
        updatedAt = now;
    }

    public boolean isVerified() { return status == CompanyStatus.VERIFIED && verifiedAt != null; }
    public boolean canRecruit() { return isVerified() && deactivatedAt == null; }
    public UUID getAccountId() { return accountId; }
    public UUID getCompanyId() { return companyId; }
    public String getSlug() { return slug; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getIndustry() { return industry; }
    public String getLocation() { return location; }
    public UUID getLogoFileId() { return logoFileId; }
    public UUID getCoverFileId() { return coverFileId; }
    public String getContactEmail() { return contactEmail; }
    public String getContactPhone() { return contactPhone; }
    public String getWebsite() { return website; }
    public boolean isFollowEnabled() { return followEnabled; }
    public boolean isMessagingEnabled() { return messagingEnabled; }
    public CompanyStatus getStatus() { return status; }
    public Instant getVerifiedAt() { return verifiedAt; }
    public Instant getDeactivatedAt() { return deactivatedAt; }
    public String getDeactivationReason() { return deactivationReason; }
    public UUID getCreatedByUserId() { return createdByUserId; }
    public Long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public CompanyPage(State state) {
        this.accountId = state.accountId();
        this.companyId = state.companyId();
        this.slug = state.slug();
        this.name = state.name();
        this.description = state.description();
        this.industry = state.industry();
        this.location = state.location();
        this.logoFileId = state.logoFileId();
        this.coverFileId = state.coverFileId();
        this.contactEmail = state.contactEmail();
        this.contactPhone = state.contactPhone();
        this.website = state.website();
        this.followEnabled = state.followEnabled();
        this.messagingEnabled = state.messagingEnabled();
        this.status = state.status();
        this.verifiedAt = state.verifiedAt();
        this.deactivatedAt = state.deactivatedAt();
        this.deactivationReason = state.deactivationReason();
        this.createdByUserId = state.createdByUserId();
        this.version = state.version();
        this.createdAt = state.createdAt();
        this.updatedAt = state.updatedAt();
    }

    public State state() {
        return new State(
            accountId, companyId, slug,
            name, description, industry,
            location, logoFileId, coverFileId,
            contactEmail, contactPhone, website,
            followEnabled, messagingEnabled, status,
            verifiedAt, deactivatedAt, deactivationReason,
            createdByUserId, version, createdAt,
            updatedAt);
    }

    public record State(
            UUID accountId, UUID companyId, String slug,
            String name, String description, String industry,
            String location, UUID logoFileId, UUID coverFileId,
            String contactEmail, String contactPhone, String website,
            boolean followEnabled, boolean messagingEnabled, CompanyStatus status,
            Instant verifiedAt, Instant deactivatedAt, String deactivationReason,
            UUID createdByUserId, Long version, Instant createdAt,
            Instant updatedAt) {}
}
