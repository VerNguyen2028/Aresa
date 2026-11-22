package com.aresa.org.entity;

import com.aresa.org.model.CompanyProfile;
import com.aresa.org.model.CompanyStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "company_page")
public class CompanyPageEntity {
    @Id
    @Column(name = "account_id", nullable = false)
    private UUID accountId;
    @Column(name = "company_id", nullable = false, unique = true)
    private UUID companyId;
    @Column(nullable = false, unique = true, columnDefinition = "text")
    private String slug;
    @Column(nullable = false, columnDefinition = "text")
    private String name;
    @Column(columnDefinition = "text")
    private String description;
    @Column(columnDefinition = "text")
    private String industry;
    @Column(columnDefinition = "text")
    private String location;
    @Column(name = "logo_file_id")
    private UUID logoFileId;
    @Column(name = "cover_file_id")
    private UUID coverFileId;
    @Column(name = "contact_email", columnDefinition = "text")
    private String contactEmail;
    @Column(name = "contact_phone", columnDefinition = "text")
    private String contactPhone;
    @Column(columnDefinition = "text")
    private String website;
    @Column(name = "follow_enabled", nullable = false)
    private boolean followEnabled;
    @Column(name = "messaging_enabled", nullable = false)
    private boolean messagingEnabled;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "text")
    private CompanyStatus status;
    @Column(name = "verified_at")
    private Instant verifiedAt;
    @Column(name = "deactivated_at")
    private Instant deactivatedAt;
    @Column(name = "deactivation_reason", columnDefinition = "text")
    private String deactivationReason;
    @Column(name = "created_by_user_id", nullable = false)
    private UUID createdByUserId;
    @Version
    @Column(nullable = false)
    private Long version;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CompanyPageEntity() {}

    public CompanyPageEntity(UUID owner, CompanyProfile profile, Instant now) {
        accountId = UUID.randomUUID();
        companyId = UUID.randomUUID();
        createdByUserId = owner;
        status = CompanyStatus.UNVERIFIED;
        createdAt = now;
        updateProfile(profile, now);
    }

    public void updateProfile(CompanyProfile profile, Instant now) {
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
}
