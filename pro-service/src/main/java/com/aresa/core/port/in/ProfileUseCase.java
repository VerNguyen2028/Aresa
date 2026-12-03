package com.aresa.core.port.in;

import java.util.Map;
import java.util.UUID;

import com.aresa.dto.JobSeekingRequest;
import com.aresa.dto.ProfileDto;
import com.aresa.dto.UpdateProfileRequest;
import com.aresa.dto.VisibilityRequest;
import com.aresa.core.model.JobSeekingPreference;

public interface ProfileUseCase {

    ProfileDto viewProfile(UUID targetId, UUID viewerId, boolean isConnection);

    ProfileDto preview(UUID ownerId, String audience);

    ProfileDto updateOwnProfile(UUID ownerId, UpdateProfileRequest req);

    Map<String, String> updateVisibility(UUID ownerId, VisibilityRequest req);

    boolean updateChangePreference(UUID ownerId, boolean enabled);

    JobSeekingPreference updateJobSeeking(UUID ownerId, JobSeekingRequest req);

    UUID updateAvatar(UUID ownerId, UUID fileId);

    UUID updateCover(UUID ownerId, UUID fileId);
}
