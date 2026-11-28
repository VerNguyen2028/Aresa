package com.aresa.med.application.port.in;

import java.util.UUID;

public record FileRef(UUID fileId, UUID fileVersion, String sha256, long sizeBytes) {
}
