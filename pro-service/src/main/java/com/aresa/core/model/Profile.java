package com.aresa.core.model;

import java.time.Instant;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Hồ sơ nghề nghiệp của thành viên (SFS-PRO-PRO-01/02). Mỗi accountId một Profile. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Profile {
    private UUID accountId;

    private String displayName;

    private String headline;

    private String location;

    private String about;

    private String contactEmail;

    private UUID avatarFileId;

    private UUID coverFileId;

    @Builder.Default
    private boolean active = true;

    private Long version;

    private Instant updatedAt;

    void touch() {
        updatedAt = Instant.now();
    }
}
