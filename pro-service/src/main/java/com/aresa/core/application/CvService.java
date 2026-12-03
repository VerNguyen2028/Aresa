package com.aresa.core.application;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.dto.SwapCvRequest;
import com.aresa.core.model.PrimaryCvReference;
import com.aresa.exception.BadRequestException;
import com.aresa.exception.ConflictException;
import com.aresa.exception.ResourceNotFoundException;
import com.aresa.core.port.out.PrimaryCvReferenceStore;

import com.aresa.core.port.in.CvUseCase;

import lombok.RequiredArgsConstructor;

/**
 * Quản lý CV chính duy nhất (SFS-PRO-PRO-14).
 * PRO chỉ swap reference nguyên tử; byte/scan do MED giữ. Đổi primary không đổi CV đơn cũ của REC.
 */
@Service
@RequiredArgsConstructor
public class CvService implements CvUseCase {

    private final PrimaryCvReferenceStore cvs;

    @Transactional(readOnly = true)
    @Override
    public PrimaryCvReference get(UUID ownerId) {
        return cvs.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Chua co CV chinh"));
    }

    @Transactional
    @Override
    public PrimaryCvReference swap(UUID ownerId, SwapCvRequest req) {
        // TODO: gọi MED GetFileState kiểm tra file READY + PDF/DOCX ≤5MB + ownership trước khi swap
        if (req.getFileId() == null || req.getFileVersion() == null) {
            throw new BadRequestException("Thieu file CV");
        }
        PrimaryCvReference current = cvs.findById(ownerId).orElse(null);
        if (current == null) {
            PrimaryCvReference created = PrimaryCvReference.builder()
                    .accountId(ownerId).fileId(req.getFileId()).fileVersion(req.getFileVersion())
                    .status("READY").updatedAt(Instant.now()).build();
            return cvs.save(created);
        }
        if (req.getExpectedVersion() != null && !req.getExpectedVersion().equals(current.getVersion())) {
            throw new ConflictException("CV da thay doi, vui long tai lai");
        }
        UUID oldFile = current.getFileId();
        current.setFileId(req.getFileId());
        current.setFileVersion(req.getFileVersion());
        current.setStatus("READY");
        current.setUpdatedAt(Instant.now());
        PrimaryCvReference saved = cvs.save(current);
        // TODO: release usage file cũ tại MED sau commit (không xóa object còn đơn REC tham chiếu)
        return saved;
    }

    @Transactional
    @Override
    public void delete(UUID ownerId) {
        PrimaryCvReference current = cvs.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Chua co CV chinh"));
        cvs.delete(current);
        // TODO: release usage tại MED; giữ object nếu REC còn ApplicationCV tham chiếu
    }

    /** Lưu CV từ draft AI đã được ứng viên duyệt (SFS-PRO-AI05). AI không tự gọi thay user. */
    @Transactional
    @Override
    public PrimaryCvReference saveFromDraft(UUID ownerId, UUID draftId, String fileVersion, Long expectedVersion) {
        if (draftId == null) {
            throw new BadRequestException("Thieu draftId");
        }
        // TODO: lấy draft từ AI + verify draft thuộc owner + tạo file MED READY rồi mới swap
        SwapCvRequest req = new SwapCvRequest();
        req.setFileId(draftId);
        req.setFileVersion(fileVersion == null ? "v1" : fileVersion);
        req.setExpectedVersion(expectedVersion);
        return swap(ownerId, req);
    }
}
