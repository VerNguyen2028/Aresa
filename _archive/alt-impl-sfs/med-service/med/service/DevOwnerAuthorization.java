package com.aresa.med.service;

import com.aresa.med.domain.FileObject;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * DEV STUB: chỉ cho người đã upload đọc. Recruiter đọc ApplicationCV cần REC.AuthorizeFileRead (gRPC) —
 * thay bằng gRPC client, và phải fail-closed (UNAVAILABLE) khi owner timeout.
 */
@Component
@Slf4j
public class DevOwnerAuthorization implements OwnerAuthorizationPort {
    @Override
    public Decision authorize(String ownerService, String resourceId, String usagePurpose,
                              int fileVersion, String principalId, FileObject file) {
        log.debug("DevOwnerAuthorization: kiểm uploader thay cho owner {}", ownerService);
        return file.getUploaderId().equals(principalId) ? Decision.ALLOW : Decision.DENY;
    }
}
