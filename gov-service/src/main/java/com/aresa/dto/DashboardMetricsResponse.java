package com.aresa.dto;

import java.time.OffsetDateTime;
import java.util.Map;

import lombok.Builder;
import lombok.Data;

/**
 * GetDashboardMetrics (CT-GOV mục 13). newUsers/jobsPublished/
 * applicationSuccessRate thuộc miền IAM/REC — GOV chưa consume event
 * thật nên MVP trả 0/không có (đã ghi rõ trong báo cáo, không suy diễn
 * số liệu giả).
 */
@Data
@Builder
public class DashboardMetricsResponse {
    private OffsetDateTime asOf;
    private Map<String, OffsetDateTime> watermarks;
    private long newUsers;
    private long jobsPublished;
    private Double applicationSuccessRate; // nullable
    private long moderationCount;
    private String metricDefinitionVersion;
}
