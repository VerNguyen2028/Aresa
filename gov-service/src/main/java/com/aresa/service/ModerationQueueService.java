package com.aresa.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.aresa.dto.ModerationQueueItemResponse;
import com.aresa.entity.CaseStatus;
import com.aresa.entity.ModerationCase;
import com.aresa.entity.ReportSource;
import com.aresa.exception.BadRequestException;
import com.aresa.repository.ModerationCaseRepository;

import lombok.RequiredArgsConstructor;

/**
 * CT-GOV.ListModerationQueue (mục 13). MVP: trả toàn bộ case OPEN,
 * lọc theo source nếu có; chưa hỗ trợ contentType filter và cursor
 * pagination thật (cần thêm khi queue đủ lớn để cần phân trang).
 */
@Service
@RequiredArgsConstructor
public class ModerationQueueService {

    private final ModerationCaseRepository moderationCaseRepository;

    public List<ModerationQueueItemResponse> list(String source) {
        List<ModerationCase> cases = moderationCaseRepository.findByStatus(CaseStatus.OPEN);

        if (source != null && !source.isBlank() && !"ALL".equalsIgnoreCase(source)) {
            ReportSource parsed = parseSource(source);
            cases = cases.stream().filter(c -> c.getSource() == parsed).toList();
        }

        return cases.stream().map(this::toItem).toList();
    }

    private ReportSource parseSource(String raw) {
        try {
            return ReportSource.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("source không hợp lệ, chỉ nhận ALL, USER_REPORT hoặc AI_FLAG");
        }
    }

    private ModerationQueueItemResponse toItem(ModerationCase c) {
        return ModerationQueueItemResponse.builder()
                .caseId(c.getId())
                .targetRef(c.getTargetType().name() + ":" + c.getTargetId())
                .reporterSafeRef(c.getReporterSafeRef())
                .reasonCode(c.getReasonCode())
                .source(c.getSource().name())
                .createdAt(c.getOpenedAt())
                .version(String.valueOf(c.getVersion()))
                .build();
    }
}
