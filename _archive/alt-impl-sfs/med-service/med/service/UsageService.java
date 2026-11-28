package com.aresa.med.service;

import com.aresa.med.common.ApiException;
import com.aresa.med.domain.*;
import com.aresa.med.dto.MedDtos.*;
import com.aresa.med.repository.FileObjectRepository;
import com.aresa.med.repository.FileUsageRepository;
import com.aresa.med.repository.UsageTombstoneRepository;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * MED-X02 + ADR-23. Quy tắc khóa: advisory(operation) TRƯỚC, rồi mới khóa hàng file. Mọi nơi dùng cùng thứ tự.
 * MED không bao giờ release chỉ vì TTL / NOT_FOUND / UNKNOWN: cần owner xác nhận ABORTED.
 */
@Service
@RequiredArgsConstructor
public class UsageService {
    private final FileObjectRepository files;
    private final FileUsageRepository usages;
    private final UsageTombstoneRepository tombstones;
    private final OutboxService outbox;

    private static String key(String owner, String op, String purpose) {
        return "usage:" + owner + ":" + op + ":" + purpose;
    }

    private static UsageResponse view(FileUsage u) {
        return new UsageResponse(u.getId(), u.getFileId(), u.getFileVersion(), u.getState());
    }

    @Transactional
    public UsageResponse reserve(ReserveRequest r) {
        usages.lock(key(r.ownerService(), r.operationId(), r.usagePurpose()));

        Optional<FileUsage> existing = usages.findByOwnerServiceAndOperationIdAndUsagePurpose(
                r.ownerService(), r.operationId(), r.usagePurpose());
        if (existing.isPresent()) {
            FileUsage u = existing.get();
            if (u.getState() == UsageState.RELEASED) {
                throw ApiException.conflict("OPERATION_ABORTED", "Operation đã bị abort, không reserve lại");
            }
            if (!u.getFileId().equals(r.fileId()) || u.getFileVersion() != r.fileVersion()
                    || !u.getResourceId().equals(r.resourceId())) {
                throw ApiException.conflict("DUPLICATE_OPERATION", "operationId đã dùng cho tệp/tài nguyên khác");
            }
            return view(u);                                    // retry cùng payload: no-op
        }
        if (tombstones.existsByOwnerServiceAndOperationIdAndUsagePurpose(
                r.ownerService(), r.operationId(), r.usagePurpose())) {
            throw ApiException.conflict("OPERATION_ABORTED", "Operation đã bị abort trước khi reserve");
        }

        FileObject f = files.findByIdForUpdate(r.fileId())
                .orElseThrow(() -> ApiException.notFound("Tệp không tồn tại"));
        if (f.getStatus() != FileStatus.READY) throw ApiException.conflict("FILE_NOT_READY", "Tệp chưa/không còn READY");
        if (f.getVersion() != r.fileVersion()) throw ApiException.conflict("VERSION_MISMATCH", "Sai phiên bản tệp");
        if (!f.getUploaderId().equals(r.principalId())) throw ApiException.forbidden("Tệp không thuộc người dùng này");

        FileUsage u = new FileUsage();
        u.setFileId(f.getId());
        u.setFileVersion(f.getVersion());
        u.setOwnerService(r.ownerService());
        u.setResourceId(r.resourceId());
        u.setUsagePurpose(r.usagePurpose());
        u.setOperationId(r.operationId());
        u.setState(UsageState.RESERVED);
        return view(usages.save(u));
    }

    @Transactional
    public UsageResponse commit(CommitRequest r) {
        usages.lock(key(r.ownerService(), r.operationId(), r.usagePurpose()));
        FileUsage u = usages.findByOwnerServiceAndOperationIdAndUsagePurpose(
                        r.ownerService(), r.operationId(), r.usagePurpose())
                .orElseThrow(() -> ApiException.notFound("Không có reservation cho operation này"));
        switch (u.getState()) {
            case COMMITTED -> { return view(u); }
            case RELEASED -> throw ApiException.conflict("OPERATION_ABORTED", "Reservation đã bị release");
            default -> {
                u.setState(UsageState.COMMITTED);
                u = usages.save(u);
                outbox.append("FileUsageCommitted", u.getId().toString(), 1,
                        Map.of("usageId", u.getId().toString(), "fileId", u.getFileId().toString(),
                                "ownerService", u.getOwnerService()));
                return view(u);
            }
        }
    }

    /** Release do owner ABORT (chưa commit). Chỉ chấp nhận ownerState=ABORTED. */
    @Transactional
    public UsageStatusResponse release(ReleaseRequest r) {
        if (r.ownerState() != OwnerState.ABORTED) {
            throw ApiException.conflict("RELEASE_REFUSED",
                    "Chưa đủ bằng chứng owner đã ABORT (" + r.ownerState() + "); giữ reservation");
        }
        usages.lock(key(r.ownerService(), r.operationId(), r.usagePurpose()));
        Optional<FileUsage> existing = usages.findByOwnerServiceAndOperationIdAndUsagePurpose(
                r.ownerService(), r.operationId(), r.usagePurpose());
        if (existing.isPresent()) {
            FileUsage u = existing.get();
            if (u.getState() == UsageState.COMMITTED) {
                throw ApiException.conflict("USAGE_COMMITTED", "Usage đã COMMITTED; dùng lifecycle-release khi gỡ tham chiếu");
            }
            if (u.getState() == UsageState.RESERVED) {
                u.setState(UsageState.RELEASED);
                usages.save(u);
                outbox.append("FileUsageReleased", u.getId().toString(), 1, Map.of("usageId", u.getId().toString()));
            }
            return new UsageStatusResponse(UsageState.RELEASED.name(), u.getId());
        }
        if (!tombstones.existsByOwnerServiceAndOperationIdAndUsagePurpose(
                r.ownerService(), r.operationId(), r.usagePurpose())) {
            UsageTombstone t = new UsageTombstone();
            t.setOwnerService(r.ownerService());
            t.setOperationId(r.operationId());
            t.setUsagePurpose(r.usagePurpose());
            tombstones.save(t);
        }
        return new UsageStatusResponse("TOMBSTONE", null);
    }

    /** Owner gỡ tham chiếu đã commit (vd đổi primary CV). Không đụng ApplicationCV vì là usage khác. */
    @Transactional
    public UsageStatusResponse lifecycleRelease(UUID usageId, LifecycleReleaseRequest r) {
        FileUsage u = usages.findById(usageId).orElseThrow(() -> ApiException.notFound("Usage không tồn tại"));
        if (!u.getOwnerService().equals(r.ownerService())) throw ApiException.forbidden("Không phải owner của usage");
        if (u.getState() == UsageState.COMMITTED) {
            u.setState(UsageState.RELEASED);
            usages.save(u);
            outbox.append("FileUsageReleased", u.getId().toString(), 2, Map.of("usageId", u.getId().toString()));
        } else if (u.getState() == UsageState.RESERVED) {
            throw ApiException.conflict("STATE_CONFLICT", "Usage chưa COMMITTED; dùng release với ownerState=ABORTED");
        }
        return new UsageStatusResponse(UsageState.RELEASED.name(), u.getId());
    }

    @Transactional(readOnly = true)
    public UsageStatusResponse status(String owner, String op, String purpose) {
        Optional<FileUsage> u = usages.findByOwnerServiceAndOperationIdAndUsagePurpose(owner, op, purpose);
        if (u.isPresent()) return new UsageStatusResponse(u.get().getState().name(), u.get().getId());
        return new UsageStatusResponse(
                tombstones.existsByOwnerServiceAndOperationIdAndUsagePurpose(owner, op, purpose) ? "TOMBSTONE" : "NONE", null);
    }
}
