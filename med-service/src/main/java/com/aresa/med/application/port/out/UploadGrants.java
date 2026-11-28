package com.aresa.med.application.port.out;

import java.util.UUID;

import com.aresa.med.domain.model.FilePurpose;
import com.aresa.med.domain.model.UploadGrant;

/** Cổng ra tới kho lưu trữ đối tượng (Azure Blob SAS trong thiết kế). Đổi kho chỉ cần thay adapter. */
public interface UploadGrants {
    UploadGrant issue(FilePurpose purpose, String ownerService, UUID fileId);
}
