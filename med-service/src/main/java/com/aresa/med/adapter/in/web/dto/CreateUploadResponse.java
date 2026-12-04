package com.aresa.med.adapter.in.web.dto;

import java.util.UUID;

import com.aresa.med.application.port.in.CreateUploadResult;

public record CreateUploadResponse(UUID uploadId, UUID fileId, UploadGrantResponse uploadGrant, String state) {

    public static CreateUploadResponse from(CreateUploadResult result) {
        return new CreateUploadResponse(result.uploadId(), result.fileId(),
                new UploadGrantResponse(result.grant().url(), result.grant().expiresAt()), result.state().name());
    }
}
