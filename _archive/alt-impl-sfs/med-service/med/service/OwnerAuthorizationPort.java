package com.aresa.med.service;

import com.aresa.med.domain.FileObject;

/** AuthorizeFileRead: owner (PRO/REC/ORG/MSG/FE/AI) quyết định ai được đọc usage. Không gọi ngược MED. */
public interface OwnerAuthorizationPort {
    enum Decision { ALLOW, DENY, UNAVAILABLE }

    Decision authorize(String ownerService, String resourceId, String usagePurpose,
                       int fileVersion, String principalId, FileObject file);
}
