package com.aresa.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aresa.dto.CreateReportRequest;
import com.aresa.entity.AbuseReport;
import com.aresa.entity.ModerationCase;
import com.aresa.entity.ReportStatus;
import com.aresa.entity.ReportTargetType;
import com.aresa.exception.ConflictException;
import com.aresa.repository.AbuseReportRepository;
import com.aresa.repository.ModerationCaseRepository;
import com.aresa.repository.ModerationDecisionRepository;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private AbuseReportRepository abuseReportRepository;

    @Mock
    private ModerationCaseRepository moderationCaseRepository;

    @Mock
    private ModerationDecisionRepository decisions;

    private ReportService reportService;

    @BeforeEach
    void setUp() {
        reportService = new ReportService(abuseReportRepository, moderationCaseRepository, decisions);
    }

    @Test
    void createReport_savesNewPendingReport_andOpensNewCase_whenNoExistingPendingReportOrCase() {
        CreateReportRequest request = new CreateReportRequest();
        request.setReporterId(UUID.randomUUID());
        request.setTargetType("POST");
        request.setTargetId(UUID.randomUUID());
        request.setReasonCode("SPAM");

        when(abuseReportRepository.findByReporterIdAndTargetTypeAndTargetIdAndStatus(
                ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any()))
                .thenReturn(Optional.empty());
        when(moderationCaseRepository.findByTargetTypeAndTargetIdAndStatus(
                ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any()))
                .thenReturn(Optional.empty());
        when(moderationCaseRepository.save(ArgumentMatchers.any(ModerationCase.class)))
                .thenAnswer(invocation -> {
                    ModerationCase c = invocation.getArgument(0);
                    c.setId(UUID.randomUUID());
                    return c;
                });
        when(abuseReportRepository.save(ArgumentMatchers.any(AbuseReport.class)))
                .thenAnswer(invocation -> {
                    AbuseReport report = invocation.getArgument(0);
                    report.setId(UUID.randomUUID());
                    return report;
                });

        var response = reportService.createReport(request);

        assertEquals(ReportStatus.PENDING.name(), response.getStatus());
        assertEquals(ReportTargetType.POST.name(), response.getTargetType());
    }

    @Test
    void createReport_throwsConflict_whenPendingReportAlreadyExists() {
        CreateReportRequest request = new CreateReportRequest();
        request.setReporterId(UUID.randomUUID());
        request.setTargetType("POST");
        request.setTargetId(UUID.randomUUID());
        request.setReasonCode("SPAM");

        when(abuseReportRepository.findByReporterIdAndTargetTypeAndTargetIdAndStatus(
                ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any()))
                .thenReturn(Optional.of(new AbuseReport()));

        assertThrows(ConflictException.class, () -> reportService.createReport(request));
    }
}
