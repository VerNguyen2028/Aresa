package com.aresa.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Hồ sơ nghề nghiệp của thành viên (SFS-PRO-PRO-01/02). Mỗi accountId một Profile. */
@Entity
@Table(name = "profiles")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Profile {
    @Id
    @Column(name = "account_id", nullable = false, updatable = false)
    private UUID accountId;

    @Column(name = "display_name", length = 100, nullable = false)
    private String displayName;

    @Column(name = "headline", length = 220)
    private String headline;

    @Column(name = "location", length = 255)
    private String location;

    @Column(name = "contact_email", length = 255)
    private String contactEmail;

    @Column(name = "avatar_file_id")
    private UUID avatarFileId;

    @Column(name = "cover_file_id")
    private UUID coverFileId;

    @Column(name = "active", nullable = false)
    @Builder.Default
    private boolean active = true;

    @Version
    private Long version;

    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    void touch() {
        updatedAt = Instant.now();
    }
}
