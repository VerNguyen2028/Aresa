package com.aresa.med.service;

import com.aresa.med.domain.*;
import com.aresa.med.repository.FileObjectRepository;
import com.aresa.med.repository.FileUsageRepository;
import com.aresa.med.repository.UploadSessionRepository;
import com.aresa.med.storage.BlobStorage;
import java.io.IOException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * MED-X04. MẶC ĐỊNH TẮT (med.cleanup.enabled=false) vì retention chưa được duyệt (OI-10).
 * Quy trình xóa: (tx) khóa file + kiểm không còn usage + đánh DELETING -> xóa byte ngoài tx -> (tx) DELETED.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CleanupService {
    private static final List<UsageState> ACTIVE = List.of(UsageState.RESERVED, UsageState.COMMITTED);

    private final UploadSessionRepository sessions;
    private final FileObjectRepository files;
    private final FileUsageRepository usages;
    private final BlobStorage storage;
    private final TransactionTemplate tx;

    @Value("${med.cleanup.enabled:false}") private boolean enabled;
    @Value("${med.cleanup.retention-days:0}") private int retentionDays;

    @Scheduled(fixedDelayString = "${med.cleanup.interval-ms:300000}",
               initialDelayString = "${med.cleanup.interval-ms:300000}")
    public void run() {
        if (!enabled) return;
        expireSessions();
        if (retentionDays > 0) deleteOrphans();
    }

    void expireSessions() {
        for (UploadSession s : sessions.findByStatusAndExpiresAtBefore(UploadStatus.UPLOADING, Instant.now())) {
            Boolean expired = tx.execute(st -> {
                UploadSession f = sessions.findByIdForUpdate(s.getId()).orElse(null);
                if (f == null || f.getStatus() != UploadStatus.UPLOADING) return false;
                f.setStatus(UploadStatus.EXPIRED);
                sessions.save(f);
                return true;
            });
            if (Boolean.TRUE.equals(expired)) {
                try { storage.delete(s.getObjectKey()); } catch (IOException e) { log.warn("Không xóa blob phiên hết hạn {}", s.getId()); }
            }
        }
    }

    void deleteOrphans() {
        Instant cutoff = Instant.now().minus(retentionDays, ChronoUnit.DAYS);
        for (UUID id : files.findOrphanIds(FileStatus.READY, cutoff, ACTIVE)) {
            String key = tx.execute(st -> {
                FileObject f = files.findByIdForUpdate(id).orElse(null);
                if (f == null || f.getStatus() != FileStatus.READY) return null;
                if (usages.existsByFileIdAndStateIn(id, ACTIVE)) return null;     // reserve chen vào => giữ lại
                f.setStatus(FileStatus.DELETING);
                files.save(f);
                return f.getStorageKey();
            });
            if (key != null) finishDelete(id, key);
        }
        for (FileObject f : files.findByStatus(FileStatus.DELETING)) finishDelete(f.getId(), f.getStorageKey());
    }

    private void finishDelete(UUID id, String key) {
        try {
            storage.delete(key);
        } catch (IOException e) {
            log.warn("Xóa byte thất bại, giữ DELETING để retry: {}", id);
            return;
        }
        tx.executeWithoutResult(st -> files.findByIdForUpdate(id).ifPresent(f -> {
            f.setStatus(FileStatus.DELETED);
            files.save(f);
        }));
    }
}
