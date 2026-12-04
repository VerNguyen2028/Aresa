package com.aresa.med.adapter.out.storage;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.aresa.med.application.port.out.UploadGrants;
import com.aresa.med.domain.model.FilePurpose;
import com.aresa.med.domain.model.UploadGrant;

/**
 * GIẢ ĐỊNH: chưa nối Azure Blob (SAS delegation) nên đây chỉ tạo URL giữ chỗ theo đúng khóa. Khi có kho thật,
 * thay lớp này bằng adapter Azure Blob, không cần sửa application hay domain.
 */
@Component
class PlaceholderUploadGrants implements UploadGrants {

    private static final long GRANT_MINUTES = 15;

    private final Clock clock;

    PlaceholderUploadGrants(Clock clock) {
        this.clock = clock;
    }

    @Override
    public UploadGrant issue(FilePurpose purpose, String ownerService, UUID fileId) {
        String url = "https://med.blob.core.windows.net/%s/%s/%s".formatted(purpose, ownerService, fileId);
        return new UploadGrant(url, OffsetDateTime.now(clock).plusMinutes(GRANT_MINUTES));
    }
}
