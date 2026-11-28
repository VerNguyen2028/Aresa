package com.aresa.med.dto;

import com.aresa.med.domain.OwnerState;
import com.aresa.med.domain.Purpose;
import com.aresa.med.domain.UploadStatus;
import com.aresa.med.domain.UsageState;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class MedDtos {
    private MedDtos() {}

    public record CreateUploadRequest(
            @NotNull Purpose purpose,
            @NotBlank @Size(max = 40) String ownerService,
            @Size(max = 100) String resourceContext,
            @NotBlank @Size(max = 255) String fileName,
            @Size(max = 100) String claimedMime,
            @NotNull @Positive Long declaredSize) {}

    public record CreateUploadResponse(UUID uploadId, String uploadUrl, long maxBytes, Instant expiresAt) {}

    public record UploadStatusResponse(UUID uploadId, UploadStatus status, UUID fileId,
                                       Integer fileVersion, String rejectReason) {}

    public record ReserveRequest(
            @NotBlank @Size(max = 64) String operationId,
            @NotNull UUID fileId,
            @NotNull @Min(1) Integer fileVersion,
            @NotBlank @Size(max = 40) String ownerService,
            @NotBlank @Size(max = 100) String resourceId,
            @NotBlank @Size(max = 40) String usagePurpose,
            @NotBlank @Size(max = 64) String principalId) {}

    public record UsageResponse(UUID usageId, UUID fileId, int fileVersion, UsageState state) {}

    public record CommitRequest(
            @NotBlank @Size(max = 40) String ownerService,
            @NotBlank @Size(max = 64) String operationId,
            @NotBlank @Size(max = 40) String usagePurpose) {}

    public record ReleaseRequest(
            @NotBlank @Size(max = 40) String ownerService,
            @NotBlank @Size(max = 64) String operationId,
            @NotBlank @Size(max = 40) String usagePurpose,
            @NotNull OwnerState ownerState) {}

    public record LifecycleReleaseRequest(@NotBlank @Size(max = 40) String ownerService) {}

    public record UsageStatusResponse(String state, UUID usageId) {}
}
