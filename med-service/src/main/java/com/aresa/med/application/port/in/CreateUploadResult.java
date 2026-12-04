package com.aresa.med.application.port.in;

import java.util.UUID;

import com.aresa.med.domain.model.FileObjectStatus;
import com.aresa.med.domain.model.UploadGrant;

public record CreateUploadResult(UUID uploadId, UUID fileId, UploadGrant grant, FileObjectStatus state) {
}
