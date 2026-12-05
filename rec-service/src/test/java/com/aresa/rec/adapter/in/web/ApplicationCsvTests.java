package com.aresa.rec.adapter.in.web;

import com.aresa.rec.application.dto.ApplicationExportRow;
import com.aresa.rec.domain.model.ApplicationStatus;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;

class ApplicationCsvTests {
    @Test
    void encodesVietnameseAndQuotesAndKeepsUserValuesAsText() {
        var row = new ApplicationExportRow(UUID.fromString("80db98d6-c7cc-42b7-b1ad-7e862a79d719"),
                "Kỹ sư AI, \"Nghiên cứu\"", ApplicationStatus.HIRED, """
                {"applicationDetails":{"fullName":"Đồng Vinh","phone":"+84900000001"}}
                """, true, Instant.parse("2026-12-05T08:00:00Z"));
        var formula = new ApplicationExportRow(row.id(), "  =1+1", ApplicationStatus.SUBMITTED,
                "{\"Họ tên\":\"Nguyễn An\"}", false, row.submittedAt());
        var csv = new String(ApplicationCsv.encode(List.of(row, formula), JsonMapper.builder().build()),
                StandardCharsets.UTF_8);

        assertTrue(csv.startsWith("\uFEFF\"Mã hồ sơ\",\"Họ và tên\""));
        assertTrue(csv.contains("\"Đồng Vinh\",\"'+84900000001\",\"Kỹ sư AI, \"\"Nghiên cứu\"\"\",\"Đã tuyển\",\"Có\""));
        assertTrue(csv.contains("\"Nguyễn An\",\"\",\"'  =1+1\",\"Đã nộp\",\"Không\""));
    }
}
