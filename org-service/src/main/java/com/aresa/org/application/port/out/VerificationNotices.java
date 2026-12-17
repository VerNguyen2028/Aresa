package com.aresa.org.application.port.out;

import java.util.UUID;

public interface VerificationNotices {
    void enqueueRejection(UUID companyId, UUID ownerId, String companyName, String reason);
}
