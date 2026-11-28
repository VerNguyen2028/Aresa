package com.aresa.med.service;

import com.aresa.med.common.ApiException;
import com.aresa.med.common.Principal;
import com.aresa.med.domain.*;
import com.aresa.med.repository.AccessAuditRepository;
import com.aresa.med.repository.FileObjectRepository;
import com.aresa.med.repository.FileUsageRepository;
import com.aresa.med.storage.BlobStorage;
import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** MED-X03: stream qua proxy sau khi owner cho phép. Không bao giờ trả URL/SAS tái sử dụng. */
@Service
@RequiredArgsConstructor
public class ReadService {
    public record ReadResult(InputStream stream, FileObject file) {}

    private final FileUsageRepository usages;
    private final FileObjectRepository files;
    private final OwnerAuthorizationPort authz;
    private final AccessAuditRepository audits;
    private final BlobStorage storage;

    public ReadResult open(Principal p, UUID usageId) {
        FileUsage u = usages.findById(usageId)
                .filter(x -> x.getState() == UsageState.COMMITTED)
                .orElseThrow(() -> ApiException.notFound("Tệp không khả dụng"));
        FileObject f = files.findById(u.getFileId())
                .filter(x -> x.getStatus() == FileStatus.READY)
                .orElseThrow(() -> ApiException.notFound("Tệp không khả dụng"));

        OwnerAuthorizationPort.Decision d = authz.authorize(u.getOwnerService(), u.getResourceId(),
                u.getUsagePurpose(), u.getFileVersion(), p.userId(), f);

        AccessAudit a = new AccessAudit();
        a.setActorId(p.userId());
        a.setUsageId(u.getId());
        a.setFileId(f.getId());
        a.setUsagePurpose(u.getUsagePurpose());
        a.setDecision(d.name());
        audits.save(a);

        return switch (d) {
            case DENY -> throw ApiException.notFound("Tệp không khả dụng");        // không lộ sự tồn tại
            case UNAVAILABLE -> throw ApiException.unavailable("Không xác minh được quyền, thử lại sau"); // fail-closed
            case ALLOW -> {
                try {
                    yield new ReadResult(storage.open(f.getStorageKey()), f);
                } catch (IOException e) {
                    throw ApiException.unavailable("Không đọc được tệp");
                }
            }
        };
    }
}
