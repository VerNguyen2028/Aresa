package com.aresa.med.application.port.in;

import java.util.UUID;

import com.aresa.med.domain.model.FilePurpose;

public record CreateUploadCommand(UUID uploaderId, FilePurpose purpose, String ownerService, long claimedSize) {
}
