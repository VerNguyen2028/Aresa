package com.aresa.service;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.dto.AbortFileUsageRequest;
import com.aresa.dto.FinalizeFileUsageRequest;
import com.aresa.dto.ReleaseFileUsageRequest;
import com.aresa.dto.ReserveFileUsageRequest;
import com.aresa.dto.UsageOperationResponse;
import com.aresa.dto.UsageOperationStatusResponse;
import com.aresa.entity.FileObject;
import com.aresa.entity.FileObjectStatus;
import com.aresa.entity.FileUsage;
import com.aresa.entity.ObjectVersion;
import com.aresa.entity.UsageState;
import com.aresa.exception.BadRequestException;
import com.aresa.exception.ConflictException;
import com.aresa.exception.IdempotencyConflictException;
import com.aresa.exception.ResourceNotFoundException;
import com.aresa.repository.FileObjectRepository;
import com.aresa.repository.FileUsageRepository;
import com.aresa.repository.ObjectVersionRepository;

import lombok.RequiredArgsConstructor;

/**
 * CT-MED mục 7 — ReserveFileUsage/FinalizeFileUsage/AbortFileUsage/
 * ReleaseFileUsage/GetOperationStatus.
 *
 * Diễn giải cần lưu ý (contract không nói rõ 100%, ghi lại quyết định
 * để review): Finalize/Abort được coi là "retry no-op" theo state hiện
 * tại (không dùng OperationLog riêng như GOV) — cùng reservationId gọi
 * Finalize nhiều lần khi đã COMMITTED thì trả lại kết quả cũ, không lỗi.
 */
@Service
@RequiredArgsConstructor
public class FileUsageService {

    private final FileUsageRepository fileUsageRepository;
    private final FileObjectRepository fileObjectRepository;
    private final ObjectVersionRepository objectVersionRepository;

    @Transactional
    public UsageOperationResponse reserve(ReserveFileUsageRequest request) {
        var maybeExisting = fileUsageRepository.findByOwnerServiceAndOperationIdAndPurpose(
                request.getOwnerService(), request.getOperationId(), request.getPurpose());
        if (maybeExisting.isPresent()) {
            FileUsage existing = maybeExisting.get();
            if (existing.getUsageState() == UsageState.ABORTED || existing.getUsageState() == UsageState.RELEASED) {
                throw new ConflictException("Operation đã ở trạng thái cuối (" + existing.getUsageState()
                        + "), không thể Reserve lại");
            }
            if (!existing.getPayloadHash().equals(request.getPayloadHash())) {
                throw new IdempotencyConflictException(
                        "operationId đã dùng với payload khác cho purpose này");
            }
            return toResponse(existing); // replay hợp lệ
        }

        FileObject fileObject = fileObjectRepository.findById(request.getFile().getFileId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy file: " + request.getFile().getFileId()));
        ObjectVersion fileVersion = objectVersionRepository.findById(request.getFile().getFileVersion())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy fileVersion: " + request.getFile().getFileVersion()));

        if (fileObject.getStatus() != FileObjectStatus.READY) {
            throw new ConflictException("File chưa READY (hiện tại: " + fileObject.getStatus() + "), không thể Reserve");
        }
        if (!fileVersion.getFileObject().getId().equals(fileObject.getId())) {
            throw new BadRequestException("fileVersion không thuộc fileId đã cho");
        }

        if (!fileVersion.getChecksumSha256().equals(request.getFile().getSha256())
                || !fileVersion.getSizeBytes().equals(request.getFile().getSizeBytes())) {
            throw new BadRequestException("sha256/sizeBytes trong FileRef không khớp ObjectVersion hiện có");
        }

        FileUsage usage = new FileUsage();
        usage.setOwnerService(request.getOwnerService());
        usage.setOperationId(request.getOperationId());
        usage.setPurpose(request.getPurpose());
        usage.setPayloadHash(request.getPayloadHash());
        usage.setFileObject(fileObject);
        usage.setFileVersion(fileVersion);
        usage.setProposedResourceId(request.getProposedResourceId());
        usage.setGrantId(request.getGrantId());
        usage.setUsageState(UsageState.RESERVED);

        FileUsage saved = fileUsageRepository.save(usage);
        return toResponse(saved);
    }

    @Transactional
    public UsageOperationResponse finalizeUsage(FinalizeFileUsageRequest request) {
        FileUsage usage = fileUsageRepository.findById(UUID.fromString(request.getReservationId()))
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy reservation: " + request.getReservationId()));

        if (usage.getUsageState() == UsageState.COMMITTED) {
            return toResponse(usage); // retry no-op
        }
        if (usage.getUsageState() == UsageState.ABORTED || usage.getUsageState() == UsageState.RELEASED) {
            throw new ConflictException("usage đã ở trạng thái cuối (" + usage.getUsageState()
                    + "), không thể Finalize");
        }

        if (!request.getOwnerService().equals(usage.getOwnerService())
                || !request.getOperationId().equals(usage.getOperationId())) {
            throw new ConflictException("reservationId không thuộc ownerService/operationId này");
        }

        usage.setResourceId(request.getResourceId());
        usage.setCommitProofRef(request.getCommitProofRef());
        usage.setUsageState(UsageState.COMMITTED);
        usage.setFinalizedAt(OffsetDateTime.now());
        FileUsage saved = fileUsageRepository.save(usage);
        return toResponse(saved);
    }

    @Transactional
    public UsageOperationResponse abort(AbortFileUsageRequest request) {
        var existing = fileUsageRepository.findByOwnerServiceAndOperationIdAndPurpose(
                request.getOwnerService(), request.getOperationId(), request.getPurpose());

        if (existing.isEmpty()) {
            // Lưu tombstone cả khi reservation chưa tồn tại (mục 7).
            FileUsage tombstone = new FileUsage();
            tombstone.setOwnerService(request.getOwnerService());
            tombstone.setOperationId(request.getOperationId());
            tombstone.setPurpose(request.getPurpose());
            tombstone.setPayloadHash(request.getPayloadHash());
            tombstone.setAbortProofRef(request.getAbortProofRef());
            tombstone.setUsageState(UsageState.ABORTED);
            tombstone.setAbortedAt(OffsetDateTime.now());
            FileUsage saved = fileUsageRepository.save(tombstone);
            return toResponse(saved);
        }

        FileUsage usage = existing.get();
        if (usage.getUsageState() == UsageState.ABORTED) {
            return toResponse(usage); // retry no-op
        }
        if (usage.getUsageState() == UsageState.COMMITTED || usage.getUsageState() == UsageState.RELEASED) {
            throw new ConflictException("usage đã ở trạng thái cuối (" + usage.getUsageState()
                    + "), COMMITTED không được Abort");
        }

        usage.setUsageState(UsageState.ABORTED);
        usage.setAbortProofRef(request.getAbortProofRef());
        usage.setAbortedAt(OffsetDateTime.now());
        FileUsage saved = fileUsageRepository.save(usage);
        return toResponse(saved);
    }

    @Transactional
    public UsageOperationResponse release(UUID usageId, ReleaseFileUsageRequest request) {
        FileUsage usage = fileUsageRepository.findById(usageId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy usage: " + usageId));

        long expectedVersion = parseVersion(request.getExpectedUsageVersion());
        if (usage.getUsageVersion() != null && usage.getUsageVersion() != expectedVersion) {
            throw new ConflictException("expectedUsageVersion không khớp usageVersion hiện tại");
        }

        if (usage.getUsageState() == UsageState.RELEASED) {
            return toResponse(usage); // retry no-op
        }
        if (usage.getUsageState() != UsageState.COMMITTED) {
            throw new ConflictException("Chỉ Release được usage đang COMMITTED, hiện tại: " + usage.getUsageState());
        }

        usage.setUsageState(UsageState.RELEASED);
        usage.setRemovalProofRef(request.getRemovalProofRef());
        usage.setReleasedAt(OffsetDateTime.now());
        FileUsage saved = fileUsageRepository.save(usage);
        return toResponse(saved);
    }

    public UsageOperationStatusResponse getOperationStatus(String ownerService, String operationId, String purpose) {
        return fileUsageRepository.findByOwnerServiceAndOperationIdAndPurpose(ownerService, operationId, purpose)
                .map(u -> UsageOperationStatusResponse.builder()
                        .state(u.getUsageState().name())
                        .fileVersion(u.getFileVersion() == null ? null : u.getFileVersion().getId())
                        .usageId(u.getId())
                        .usageVersion(String.valueOf(u.getUsageVersion()))
                        .build())
                .orElseGet(() -> UsageOperationStatusResponse.builder().state("NOT_FOUND").build());
    }

    private long parseVersion(String raw) {
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException ex) {
            throw new BadRequestException("expectedUsageVersion phải là số nguyên dạng chuỗi");
        }
    }

    private UsageOperationResponse toResponse(FileUsage usage) {
        return UsageOperationResponse.builder()
                .reservationId(usage.getId())
                .usageId(usage.getId())
                .usageState(usage.getUsageState().name())
                .usageVersion(String.valueOf(usage.getUsageVersion()))
                .build();
    }
}
