package com.aresa.service;

import java.time.OffsetDateTime;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.aresa.dto.DashboardMetricsResponse;
import com.aresa.repository.ModerationDecisionRepository;

import lombok.RequiredArgsConstructor;

/**
 * CT-GOV.GetDashboardMetrics (mục 13). newUsers/jobsPublished/
 * applicationSuccessRate thuộc miền IAM/REC — GOV chưa có consumer event
 * tối thiểu (ReportCreated/AccountRegistered/JobPublished/
 * ApplicationSubmitted như SRS mô tả) nên KHÔNG bịa số liệu, trả 0 và
 * ghi rõ trong watermarks rằng nguồn đó chưa nối.
 */
@Service
@RequiredArgsConstructor
public class DashboardMetricsService {

    private static final String METRIC_DEFINITION_VERSION = "v1-mvp";

    private final ModerationDecisionRepository moderationDecisionRepository;

    public DashboardMetricsResponse get() {
        OffsetDateTime now = OffsetDateTime.now();
        return DashboardMetricsResponse.builder()
                .asOf(now)
                .watermarks(Map.of(
                        "moderation", now,
                        "newUsers", now,   // nguồn IAM chưa nối, watermark chỉ đánh dấu thời điểm gọi
                        "jobsPublished", now)) // nguồn REC chưa nối
                .newUsers(0) // GAP: chưa consume AccountRegistered
                .jobsPublished(0) // GAP: chưa consume JobPublished
                .applicationSuccessRate(null) // GAP: chưa consume ApplicationSubmitted
                .moderationCount(moderationDecisionRepository.count())
                .metricDefinitionVersion(METRIC_DEFINITION_VERSION)
                .build();
    }
}
