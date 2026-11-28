package com.aresa.gov.service;

import com.aresa.gov.common.Principal;
import com.aresa.gov.domain.ActionStatus;
import com.aresa.gov.domain.CaseStatus;
import com.aresa.gov.domain.ReportStatus;
import com.aresa.gov.dto.GovDtos.MetricsResponse;
import com.aresa.gov.repository.AbuseReportRepository;
import com.aresa.gov.repository.EnforcementActionRepository;
import com.aresa.gov.repository.ModerationCaseRepository;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** KPI tối thiểu từ DB của GOV. Công thức KPI nghiệp vụ (tỷ lệ ứng tuyển...) chưa chốt (OI-08) nên chưa có. */
@Service
@RequiredArgsConstructor
public class MetricsService {
    private final AbuseReportRepository reports;
    private final ModerationCaseRepository cases;
    private final EnforcementActionRepository actions;

    @Transactional(readOnly = true)
    public MetricsResponse get(Principal p) {
        p.require("admin.manage");
        return new MetricsResponse(Instant.now(),
                reports.countByStatus(ReportStatus.PENDING), reports.countByStatus(ReportStatus.RESOLVED),
                reports.countByStatus(ReportStatus.DISMISSED),
                cases.countByStatus(CaseStatus.OPEN), cases.countByStatus(CaseStatus.DECIDED),
                actions.countByStatus(ActionStatus.PENDING), actions.countByStatus(ActionStatus.APPLIED),
                actions.countByStatus(ActionStatus.FAILED));
    }
}
