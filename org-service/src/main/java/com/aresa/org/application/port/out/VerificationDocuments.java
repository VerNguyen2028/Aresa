package com.aresa.org.application.port.out;

import com.aresa.org.application.dto.VerificationDocument;
import java.util.Optional;
import java.util.UUID;

public interface VerificationDocuments {
    void store(UUID companyId, VerificationDocument document);
    boolean exists(UUID companyId, UUID documentId);
    Optional<VerificationDocument> find(UUID companyId, UUID documentId);
}
