package com.aresa.gov.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.aresa.gov.application.port.in.ReportView;
import com.aresa.gov.application.port.in.SubmitReportCommand;
import com.aresa.gov.application.port.out.AbuseReports;
import com.aresa.gov.application.port.out.ModerationCases;
import com.aresa.gov.application.port.out.OperationLocks;
import com.aresa.gov.domain.exception.ConflictException;
import com.aresa.gov.domain.exception.ValidationException;
import com.aresa.gov.domain.model.AbuseReport;
import com.aresa.gov.domain.model.CaseStatus;
import com.aresa.gov.domain.model.ModerationCase;
import com.aresa.gov.domain.model.ReportStatus;
import com.aresa.gov.domain.model.ReportTargetType;

/** Kiểm thử nghiệp vụ bằng cổng ra giả trong bộ nhớ: không cần Spring, không cần cơ sở dữ liệu. */
class ReportServiceTest {

    private InMemoryReports reports;
    private InMemoryCases cases;
    private ReportService service;

    @BeforeEach
    void setUp() {
        reports = new InMemoryReports();
        cases = new InMemoryCases();
        service = new ReportService(reports, cases, key -> { });
    }

    private static SubmitReportCommand command(UUID reporter, UUID target) {
        return new SubmitReportCommand(reporter, ReportTargetType.POST, target, "SPAM", "mô tả");
    }

    @Test
    void firstReportOpensCaseAndIsPending() {
        UUID target = UUID.randomUUID();

        ReportView view = service.submit(command(UUID.randomUUID(), target));

        assertEquals(ReportStatus.PENDING, view.status());
        assertEquals(1, cases.items.size());
        assertEquals(CaseStatus.OPEN, cases.items.get(0).getStatus());
        assertEquals("SPAM", cases.items.get(0).getReasonCode());
    }

    @Test
    void samePersonCannotReportSameTargetWhilePending() {
        UUID reporter = UUID.randomUUID();
        UUID target = UUID.randomUUID();
        service.submit(command(reporter, target));

        assertThrows(ConflictException.class, () -> service.submit(command(reporter, target)));
        assertEquals(1, reports.items.size());
    }

    @Test
    void differentReportersShareTheSameOpenCase() {
        UUID target = UUID.randomUUID();
        service.submit(command(UUID.randomUUID(), target));
        service.submit(command(UUID.randomUUID(), target));

        assertEquals(1, cases.items.size());
        assertEquals(reports.items.get(0).getCaseId(), reports.items.get(1).getCaseId());
    }

    @Test
    void differentTargetsOpenDifferentCases() {
        UUID reporter = UUID.randomUUID();
        service.submit(command(reporter, UUID.randomUUID()));
        service.submit(command(reporter, UUID.randomUUID()));

        assertEquals(2, cases.items.size());
        assertNotEquals(reports.items.get(0).getCaseId(), reports.items.get(1).getCaseId());
    }

    @Test
    void blankReasonIsRejected() {
        SubmitReportCommand bad = new SubmitReportCommand(UUID.randomUUID(), ReportTargetType.POST,
                UUID.randomUUID(), "  ", null);
        assertThrows(ValidationException.class, () -> service.submit(bad));
    }

    @Test
    void listByStatusFilters() {
        service.submit(command(UUID.randomUUID(), UUID.randomUUID()));

        assertEquals(1, service.listByStatus(ReportStatus.PENDING).size());
        assertTrue(service.listByStatus(ReportStatus.RESOLVED).isEmpty());
        assertEquals(1, service.listAll().size());
    }

    @Test
    void parsersRejectUnknownValues() {
        assertEquals(ReportTargetType.COMPANY, ReportTargetType.parse("company"));
        assertThrows(ValidationException.class, () -> ReportTargetType.parse("USER"));
        assertThrows(ValidationException.class, () -> ReportTargetType.parse(null));
        assertThrows(ValidationException.class, () -> ReportStatus.parse("nope"));
    }

    // ---- cổng ra giả ----
    static class InMemoryReports implements AbuseReports {
        final List<AbuseReport> items = new ArrayList<>();

        @Override
        public Optional<AbuseReport> findPending(UUID reporterId, ReportTargetType type, UUID targetId) {
            return items.stream().filter(r -> r.getReporterId().equals(reporterId)
                    && r.getTargetType() == type && r.getTargetId().equals(targetId)
                    && r.getStatus() == ReportStatus.PENDING).findFirst();
        }

        @Override
        public List<AbuseReport> findAll() {
            return List.copyOf(items);
        }

        @Override
        public List<AbuseReport> findByStatus(ReportStatus status) {
            return items.stream().filter(r -> r.getStatus() == status).toList();
        }

        @Override
        public AbuseReport save(AbuseReport r) {
            AbuseReport stored = AbuseReport.restore(UUID.randomUUID(), r.getReporterId(), r.getTargetType(),
                    r.getTargetId(), r.getReasonCode(), r.getDescription(), r.getStatus(), r.getCaseId(),
                    OffsetDateTime.now());
            items.add(stored);
            return stored;
        }
    }

    static class InMemoryCases implements ModerationCases {
        final List<ModerationCase> items = new ArrayList<>();

        @Override
        public Optional<ModerationCase> findOpen(ReportTargetType type, UUID targetId) {
            return items.stream().filter(c -> c.getTargetType() == type && c.getTargetId().equals(targetId)
                    && c.getStatus() == CaseStatus.OPEN).findFirst();
        }

        @Override
        public ModerationCase save(ModerationCase c) {
            ModerationCase stored = ModerationCase.restore(UUID.randomUUID(), c.getTargetType(), c.getTargetId(),
                    c.getStatus(), c.getSource(), c.getReasonCode(), 0L, OffsetDateTime.now());
            items.add(stored);
            return stored;
        }
    }
}
