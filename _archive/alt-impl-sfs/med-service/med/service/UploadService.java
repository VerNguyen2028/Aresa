package com.aresa.med.service;

import com.aresa.med.common.ApiException;
import com.aresa.med.common.Principal;
import com.aresa.med.domain.*;
import com.aresa.med.dto.MedDtos.*;
import com.aresa.med.repository.FileObjectRepository;
import com.aresa.med.repository.ScanResultRepository;
import com.aresa.med.repository.UploadSessionRepository;
import com.aresa.med.scan.MalwareScanner;
import com.aresa.med.scan.ScanOutcome;
import com.aresa.med.storage.BlobStorage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * MED-X01. UPLOADING -> QUARANTINED -> READY | REJECTED.
 * complete() tách 3 pha: (tx) claim -> (ngoài tx) sniff+scan -> (tx) finalize,
 * để không giữ khóa DB trong lúc gọi scanner.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class UploadService {
    private static final Pattern UNSAFE_NAME = Pattern.compile("[^\\p{L}\\p{N}._ -]");

    private final UploadSessionRepository sessions;
    private final FileObjectRepository files;
    private final ScanResultRepository scans;
    private final BlobStorage storage;
    private final MalwareScanner scanner;
    private final LimitPolicy limits;
    private final OutboxService outbox;
    private final TransactionTemplate tx;

    @Value("${med.upload.session-ttl-minutes:30}")
    private int ttlMinutes;

    // ---------- 1) tạo session ----------
    public CreateUploadResponse create(Principal p, CreateUploadRequest r) {
        long max = limits.maxBytes(r.purpose()).orElseThrow(() -> ApiException.unprocessable(
                "PURPOSE_NOT_ENABLED", "Purpose " + r.purpose() + " chưa có giới hạn được duyệt nên chưa mở"));
        if (r.declaredSize() > max) {
            throw ApiException.tooLarge("Tệp vượt giới hạn " + max + " byte cho " + r.purpose());
        }
        UUID id = UUID.randomUUID();
        UploadSession s = new UploadSession();
        s.setId(id);
        s.setUploaderId(p.userId());
        s.setPurpose(r.purpose());
        s.setOwnerService(r.ownerService());
        s.setResourceContext(r.resourceContext());
        s.setFileName(sanitize(r.fileName()));
        s.setClaimedMime(r.claimedMime());
        s.setDeclaredSize(r.declaredSize());
        s.setObjectKey("quarantine/" + id);
        s.setStatus(UploadStatus.UPLOADING);
        s.setCreatedAt(Instant.now());
        s.setExpiresAt(Instant.now().plus(ttlMinutes, ChronoUnit.MINUTES));
        sessions.save(s);
        return new CreateUploadResponse(id, "/api/v1/media/uploads/" + id + "/content", max, s.getExpiresAt());
    }

    // ---------- 2) nhận byte (dev: qua MED; prod: client PUT thẳng Blob bằng SAS) ----------
    public void receive(Principal p, UUID id, InputStream body) {
        UploadSession s = owned(p, id);
        if (s.getStatus() != UploadStatus.UPLOADING) {
            throw ApiException.conflict("STATE_CONFLICT", "Upload không ở trạng thái UPLOADING");
        }
        if (s.getExpiresAt().isBefore(Instant.now())) throw ApiException.gone("Phiên upload đã hết hạn");
        long max = limits.maxBytes(s.getPurpose()).orElseThrow(() ->
                ApiException.unprocessable("PURPOSE_NOT_ENABLED", "Purpose chưa được mở"));
        BlobStorage.WriteResult w;
        try {
            w = storage.write(s.getObjectKey(), body, max);
        } catch (IOException e) {
            throw ApiException.unavailable("Không ghi được tệp");
        }
        tx.executeWithoutResult(st -> {
            UploadSession fresh = sessions.findByIdForUpdate(id).orElseThrow();
            if (fresh.getStatus() != UploadStatus.UPLOADING) {
                throw ApiException.conflict("STATE_CONFLICT", "Upload đã chuyển trạng thái");
            }
            fresh.setReceivedSize(w.size());
            fresh.setSha256(w.sha256());
            sessions.save(fresh);
        });
    }

    // ---------- 3) complete ----------
    private record Plan(boolean done, UploadStatusResponse response, UUID sessionId, Purpose purpose,
                        String objectKey, long declared, long received) {}

    private record Outcome(Kind kind, FileType type, String code, ScanOutcome scan) {
        enum Kind { OK, REJECT, RETRY }
        static Outcome ok(FileType t, ScanOutcome s) { return new Outcome(Kind.OK, t, null, s); }
        static Outcome reject(String code, ScanOutcome s) { return new Outcome(Kind.REJECT, null, code, s); }
        static Outcome reject(String code) { return reject(code, null); }
        static Outcome retry(ScanOutcome s) { return new Outcome(Kind.RETRY, null, "SCAN_PENDING", s); }
    }

    public UploadStatusResponse complete(Principal p, UUID id) {
        Plan plan = Objects.requireNonNull(tx.execute(st -> claim(p, id)));
        if (plan.done()) return plan.response();
        Outcome out = inspect(plan);
        return Objects.requireNonNull(tx.execute(st -> finalizeUpload(id, out)));
    }

    private Plan claim(Principal p, UUID id) {
        UploadSession s = sessions.findByIdForUpdate(id)
                .filter(x -> x.getUploaderId().equals(p.userId()))
                .orElseThrow(() -> ApiException.notFound("Upload không tồn tại"));
        if (s.getStatus() == UploadStatus.READY || s.getStatus() == UploadStatus.REJECTED
                || s.getStatus() == UploadStatus.EXPIRED) {
            return new Plan(true, toResponse(s), null, null, null, 0, 0);      // idempotent
        }
        if (s.getStatus() == UploadStatus.UPLOADING && s.getExpiresAt().isBefore(Instant.now())) {
            throw ApiException.gone("Phiên upload đã hết hạn");
        }
        if (s.getReceivedSize() == null) {
            throw ApiException.conflict("NO_CONTENT", "Chưa nhận được nội dung tệp");
        }
        s.setStatus(UploadStatus.QUARANTINED);
        sessions.save(s);
        return new Plan(false, null, s.getId(), s.getPurpose(), s.getObjectKey(), s.getDeclaredSize(), s.getReceivedSize());
    }

    private Outcome inspect(Plan plan) {
        if (plan.received() == 0) return Outcome.reject("EMPTY_FILE");
        if (plan.declared() != plan.received()) return Outcome.reject("SIZE_MISMATCH");
        Path path = storage.toLocalPath(plan.objectKey());
        try {
            Optional<FileType> type = FileSniffer.sniff(path);
            if (type.isEmpty() || !plan.purpose().allows(type.get())) return Outcome.reject("UNSUPPORTED_TYPE");
            if (plan.purpose() == Purpose.AVATAR && type.get() == FileType.GIF && FileSniffer.isAnimatedGif(path)) {
                return Outcome.reject("ANIMATED_GIF_NOT_ALLOWED");
            }
            ScanOutcome so = scanner.scan(path);
            return switch (so.verdict()) {
                case CLEAN -> Outcome.ok(type.get(), so);
                case INFECTED -> Outcome.reject("MALWARE_DETECTED", so);
                case ERROR -> Outcome.retry(so);
            };
        } catch (IOException e) {
            log.warn("Inspect IO error for {}: {}", plan.sessionId(), e.getMessage());
            return Outcome.retry(ScanOutcome.error("IO_ERROR"));
        }
    }

    private UploadStatusResponse finalizeUpload(UUID id, Outcome out) {
        UploadSession s = sessions.findByIdForUpdate(id).orElseThrow();
        if (s.getStatus() != UploadStatus.QUARANTINED) return toResponse(s);   // request khác đã xong
        if (out.scan() != null) {
            ScanResult sr = new ScanResult();
            sr.setSessionId(id);
            sr.setVerdict(out.scan().verdict());
            sr.setDetail(out.scan().detail());
            scans.save(sr);
        }
        switch (out.kind()) {
            case RETRY -> {
                // Scan lỗi/timeout: giữ QUARANTINED, client gọi complete lại. KHÔNG coi là sạch.
                return toResponse(s);
            }
            case REJECT -> {
                s.setStatus(UploadStatus.REJECTED);
                s.setRejectReason(out.code());
                sessions.save(s);
                try { storage.delete(s.getObjectKey()); } catch (IOException e) { log.warn("Không xóa được blob bị từ chối"); }
                outbox.append("FileRejected", id.toString(), 1,
                        Map.of("uploadId", id.toString(), "purpose", s.getPurpose().name(), "reasonCode", out.code()));
                return toResponse(s);
            }
            default -> {
                UUID fileId = UUID.randomUUID();
                String key = "files/" + fileId + "/v1";
                try {
                    storage.move(s.getObjectKey(), key);
                } catch (IOException e) {
                    throw ApiException.unavailable("Không chuyển được tệp sang vùng READY");
                }
                FileObject f = new FileObject();
                f.setId(fileId);
                f.setUploaderId(s.getUploaderId());
                f.setPurpose(s.getPurpose());
                f.setFileType(out.type());
                f.setSizeBytes(s.getReceivedSize());
                f.setSha256(s.getSha256());
                f.setStorageKey(key);
                f.setStatus(FileStatus.READY);
                f.setVersion(1);
                f.setCreatedAt(Instant.now());
                files.save(f);
                s.setStatus(UploadStatus.READY);
                s.setFileId(fileId);
                sessions.save(s);
                outbox.append("FileReady", fileId.toString(), 1,
                        Map.of("fileId", fileId.toString(), "fileVersion", 1, "purpose", s.getPurpose().name(),
                                "sizeBytes", f.getSizeBytes(), "sha256", f.getSha256()));
                return toResponse(s);
            }
        }
    }

    public UploadStatusResponse status(Principal p, UUID id) {
        return toResponse(owned(p, id));
    }

    // ---------- helpers ----------
    private UploadSession owned(Principal p, UUID id) {
        return sessions.findByIdAndUploaderId(id, p.userId())
                .orElseThrow(() -> ApiException.notFound("Upload không tồn tại"));
    }

    private static UploadStatusResponse toResponse(UploadSession s) {
        return new UploadStatusResponse(s.getId(), s.getStatus(), s.getFileId(),
                s.getFileId() == null ? null : 1, s.getRejectReason());
    }

    private static String sanitize(String name) {
        int i = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        String base = UNSAFE_NAME.matcher(i >= 0 ? name.substring(i + 1) : name).replaceAll("_").trim();
        if (base.isEmpty()) base = "file";
        return base.length() > 255 ? base.substring(0, 255) : base;
    }
}
