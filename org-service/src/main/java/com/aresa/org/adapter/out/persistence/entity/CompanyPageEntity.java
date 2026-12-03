package com.aresa.org.adapter.out.persistence.entity;

import com.aresa.org.domain.model.CompanyProfile;
import com.aresa.org.domain.model.CompanyStatus;
import com.aresa.org.domain.model.CompanyPage;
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

    public CompanyPage toDomain() {
        return new CompanyPage(new CompanyPage.State(
            accountId, companyId, slug,
            name, description, industry,
            location, logoFileId, coverFileId,
            contactEmail, contactPhone, website,
            followEnabled, messagingEnabled, status,
            verifiedAt, deactivatedAt, deactivationReason,
            createdByUserId, version, createdAt,
            updatedAt));
    }

    public static CompanyPageEntity from(CompanyPage value) {
        var state = value.state();
        var entity = new CompanyPageEntity();
        entity.accountId = state.accountId();
        entity.companyId = state.companyId();
        entity.slug = state.slug();
        entity.name = state.name();
        entity.description = state.description();
        entity.industry = state.industry();
        entity.location = state.location();
        entity.logoFileId = state.logoFileId();
        entity.coverFileId = state.coverFileId();
        entity.contactEmail = state.contactEmail();
        entity.contactPhone = state.contactPhone();
        entity.website = state.website();
        entity.followEnabled = state.followEnabled();
        entity.messagingEnabled = state.messagingEnabled();
        entity.status = state.status();
        entity.verifiedAt = state.verifiedAt();
        entity.deactivatedAt = state.deactivatedAt();
        entity.deactivationReason = state.deactivationReason();
        entity.createdByUserId = state.createdByUserId();
        entity.version = state.version();
        entity.createdAt = state.createdAt();
        entity.updatedAt = state.updatedAt();
        return entity;
    }
}
