package com.aresa.service;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.dto.ExportStatusResponse;
import com.aresa.dto.RequestExportRequest;
import com.aresa.entity.ExportFormat;
import com.aresa.entity.ExportJob;
import com.aresa.entity.OperationLog;
import com.aresa.exception.BadRequestException;
import com.aresa.exception.ConflictException;
import com.aresa.exception.ResourceNotFoundException;
import com.aresa.repository.ExportJobRepository;

import lombok.RequiredArgsConstructor;

/**
 * CT-GOV.RequestReportExport / GetExportStatus (mục 13). MVP: tạo job
 * QUEUED, KHÔNG có worker sinh XLSX/PDF thật và KHÔNG upload qua MED —
 * cần nối 2 việc đó ở bước sau (worker export theo AS-09, xuất file
 * qua MED rồi gắn usageId).
 */
@Service
@RequiredArgsConstructor
public class ExportService {

    private final ExportJobRepository exportJobRepository;
    private final IdempotencyService idempotencyService;

    @Transactional
    public ExportStatusResponse requestExport(RequestExportRequest request, UUID requestedBy) {
        // Idempotent theo CommandContext (mục 2): retry cùng key + cùng payload trả lại job cũ, không tạo job thứ hai.
        Optional<OperationLog> existing = idempotencyService.begin(request.getCommandContext());
        if (existing.isPresent()) {
            OperationLog log = existing.get();
            if (log.getResourceId() == null) {
                throw new ConflictException("Operation trước đó chưa hoàn tất hoặc đã thất bại (state="
                        + log.getState() + "); hãy tra GetOperationStatus hoặc dùng idempotencyKey mới");
            }
            return getStatus(UUID.fromString(log.getResourceId()));
        }

        ExportFormat format = parseFormat(request.getFormat());

        ExportJob job = new ExportJob();
        job.setFormat(format);
        job.setRequestedBy(requestedBy);
        ExportJob saved = exportJobRepository.save(job);
        idempotencyService.commit(request.getCommandContext().getOperationId(), saved.getId().toString());

        return toResponse(saved);
    }

    public ExportStatusResponse getStatus(UUID exportId) {
        ExportJob job = exportJobRepository.findById(exportId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy export: " + exportId));
        return toResponse(job);
    }

    private ExportFormat parseFormat(String raw) {
        try {
            return ExportFormat.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("format không hợp lệ, chỉ nhận PDF hoặc XLSX");
        }
    }

    private ExportStatusResponse toResponse(ExportJob job) {
        return ExportStatusResponse.builder()
                .exportId(job.getId())
                .state(job.getState().name())
                .usageId(job.getUsageId())
                .createdAt(job.getCreatedAt())
                .build();
    }
}
