package com.example.oidcbff.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Local application user persisted in PostgreSQL ({@code app_db.app_users}) via JIT provisioning
 * and permanently linked to Keycloak's {@code user_entity.id} through {@link #keycloakSub}.
 */
@Entity
@Table(name = "app_users")
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "keycloak_sub", nullable = false, unique = true, length = 128)
    private String keycloakSub;

    @Column(length = 320)
    private String email;

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified;

    @Column(name = "full_name", length = 255)
    private String fullName;

    @Column(name = "preferred_username", length = 255)
    private String preferredUsername;

    @Column(name = "identity_provider", nullable = false, length = 64)
    private String identityProvider;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "last_login_at", nullable = false)
    private Instant lastLoginAt;

    @Column(name = "account_type", length = 32)
    private String accountType;

    @Column(name = "status", length = 32)
    private String status;

    @Column(name = "status_reason", length = 1000)
    private String statusReason;

    @Column(name = "record_version")
    private Integer recordVersion;

    protected AppUser() {
    }

    private AppUser(
            String keycloakSub,
            String email,
            boolean emailVerified,
            String fullName,
            String preferredUsername,
            String identityProvider,
            Instant createdAt,
            Instant lastLoginAt) {
        this.keycloakSub = keycloakSub;
        this.email = email;
        this.emailVerified = emailVerified;
        this.fullName = fullName;
        this.preferredUsername = preferredUsername;
        this.identityProvider = identityProvider;
        this.createdAt = createdAt;
        this.lastLoginAt = lastLoginAt;
    }

    public static AppUser create(
            String keycloakSub,
            String email,
            boolean emailVerified,
            String fullName,
            String preferredUsername,
            String identityProvider,
            Instant now) {
        return new AppUser(
                keycloakSub,
                email,
                emailVerified,
                fullName,
                preferredUsername,
                identityProvider,
                now,
                now);
    }

    public void updateOnLogin(
            String email,
            boolean emailVerified,
            String fullName,
            String preferredUsername,
            String identityProvider,
            Instant now) {
        this.email = email;
        this.emailVerified = emailVerified;
        this.fullName = fullName;
        this.preferredUsername = preferredUsername;
        this.identityProvider = identityProvider;
        this.lastLoginAt = now;
    }

    public UUID getId() {
        return id;
    }

    public String getKeycloakSub() {
        return keycloakSub;
    }

    public String getEmail() {
        return email;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPreferredUsername() {
        return preferredUsername;
    }

    public String getIdentityProvider() {
        return identityProvider;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getLastLoginAt() {
        return lastLoginAt;
    }

    public String getAccountType() {
        return "COMPANY".equalsIgnoreCase(accountType) ? "COMPANY" : "MEMBER";
    }

    public String getStatus() {
        return (status != null && !status.isBlank()) ? status : "ACTIVE";
    }

    public String getStatusReason() {
        return statusReason;
    }

    public int getRecordVersion() {
        return recordVersion != null ? recordVersion : 0;
    }

    public boolean isActive() {
        return "ACTIVE".equalsIgnoreCase(getStatus());
    }

    public boolean isDeleted() {
        return "DELETED".equalsIgnoreCase(getStatus());
    }

    public void promoteToCompany() {
        if (isActive()) {
            this.accountType = "COMPANY";
        }
    }

    public void applyAdminDecision(String action, String reason) {
        String normalized = action != null ? action.trim().toUpperCase() : "";
        switch (normalized) {
            case "LOCK" -> this.status = "LOCKED";
            case "UNLOCK" -> this.status = "ACTIVE";
            case "DELETE" -> this.status = "DELETED";
            default -> throw new IllegalArgumentException("Unsupported account action: " + action);
        }
        this.statusReason = (reason != null && !reason.isBlank()) ? reason.trim() : null;
        this.recordVersion = getRecordVersion() + 1;
    }
}
